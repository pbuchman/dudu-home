package com.pbuchman.duduhome.roborock;

import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.AtomicFile;
import android.view.KeyEvent;
import android.view.View;
import android.widget.TextView;
import com.pbuchman.duduhome.R;
import com.pbuchman.duduhome.automation.DailyCleaning;
import com.pbuchman.duduhome.automation.HomeAction;
import com.pbuchman.duduhome.automation.HomeActions;
import com.pbuchman.duduhome.automation.ProgressBus;
import com.pbuchman.duduhome.gate.GateNumberStore;
import com.pbuchman.duduhome.ui.MainActivity;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import org.json.JSONObject;
import static com.pbuchman.duduhome.automation.DetectionProgress.*;

/** Real Activity, executor and admission. Only the test process intercepts HTTPS. */
public final class RoborockCancellationUiChecks {
    private enum Barrier { BEFORE_SEND, BEFORE_RESPONSE }
    private final Instrumentation i;
    private final Context app;
    private final AtomicReference<Wire> expected = new AtomicReference<>();
    private MainActivity screen;

    private RoborockCancellationUiChecks(Instrumentation i) {
        this.i = i;
        app = i.getTargetContext();
    }

    public static void run(Instrumentation i) throws Exception {
        new RoborockCancellationUiChecks(i).run();
    }

    private void run() throws Exception {
        File credentials = new File(app.getNoBackupFilesDir(), "roborock.enc");
        check(!credentials.exists() && !new File(credentials + ".bak").exists()
                && !new File(credentials + ".new").exists(), "credential store must be empty");
        GateNumberStore numbers = new GateNumberStore(app);
        String prior = numbers.read();
        check(prior == null || "000000000".equals(prior), "gate fixture must be synthetic");
        var gate = app.getSharedPreferences("gate_settings", 0);
        var daily = app.getSharedPreferences("daily_cleaning", 0);
        var robotState = app.getSharedPreferences("roborock_state", 0);
        boolean hadRejection = robotState.contains("rejected");
        boolean rejected = robotState.getBoolean("rejected", false);
        long oldDay = daily.getLong("last_attempt_day", Long.MIN_VALUE);
        var configuration = new JSONObject(RoborockChecks.FIXTURE).put("full_mop_routine_id", 8).toString();

        // Install last in the standard suite; unrecognized HTTPS cannot fall back to a real connection.
        URL.setURLStreamHandlerFactory(protocol -> !"https".equals(protocol) ? null : new URLStreamHandler() {
            @Override protected URLConnection openConnection(URL url) throws IOException {
                Wire wire = expected.get();
                if (wire == null || !wire.accepts(url)) throw new IOException("unexpected HTTPS in cancellation fixture");
                return wire.open(url);
            }
        });
        List<String> failures = new ArrayList<>();
        try {
            if (prior == null) check(numbers.save("000000000"), "save synthetic gate fixture");
            check(new RoborockStore(app).save(configuration), "save synthetic routine fixtures");
            for (String scenario : List.of("cleaning-sent", "mop-sent", "automatic-unsent", "automatic-sent",
                    "automatic-open-menu", "already-cleaned-and-stale", "destroyed")) {
                check(daily.edit().remove("last_attempt_day").commit(), "reset synthetic daily reservation");
                try {
                    switch (scenario) {
                        case "cleaning-sent" -> holdAndCancel(scenario, R.id.full_cleaning_button, Barrier.BEFORE_RESPONSE);
                        case "mop-sent" -> holdAndCancel(scenario, R.id.full_mop_button, Barrier.BEFORE_RESPONSE);
                        case "automatic-unsent" -> holdAndCancel(scenario, 0, Barrier.BEFORE_SEND);
                        case "automatic-sent" -> holdAndCancel(scenario, 0, Barrier.BEFORE_RESPONSE);
                        case "automatic-open-menu" -> {
                            openMenu();
                            holdAndCancel(scenario, 0, Barrier.BEFORE_RESPONSE);
                        }
                        case "already-cleaned-and-stale" -> alreadyCleaned();
                        case "destroyed" -> destroyedWhileCancelling();
                        default -> throw new AssertionError(scenario);
                    }
                    report(scenario + ": PASS");
                } catch (AssertionError failure) {
                    failures.add(scenario + ": " + failure.getMessage());
                } finally {
                    disarm();
                    if (screen != null) {
                        MainActivity old = screen;
                        main(old::finish);
                        awaitMain(old::isDestroyed, "fixture Activity destroyed");
                        screen = null;
                    }
                    await(() -> !HomeActions.busy(), "fixture lease released");
                }
            }
        } finally {
            new AtomicFile(credentials).delete();
            var state = robotState.edit();
            check((hadRejection ? state.putBoolean("rejected", rejected) : state.remove("rejected")).commit(),
                    "restore synthetic credential state");
            var quota = daily.edit();
            check((oldDay == Long.MIN_VALUE ? quota.remove("last_attempt_day") : quota.putLong("last_attempt_day", oldDay)).commit(),
                    "restore synthetic daily quota");
            if (prior == null) check(gate.edit().remove("gate_number").remove("configured_at").commit(),
                    "remove synthetic gate fixture");
        }
        check(failures.isEmpty(), String.join(" | ", failures));
    }

    private void holdAndCancel(String scenario, int tile, Barrier barrier) {
        boolean automatic = tile == 0;
        boolean sent = barrier == Barrier.BEFORE_RESPONSE;
        // A background delivery opens its own Activity if there is no menu to return to.
        boolean closes = automatic && screen == null;
        Wire wire = arm(tile == R.id.full_mop_button, barrier);
        long attempt = automatic ? startAutomatic() : startTile(tile);
        waitFor(wire.arrived, "transport reached synthetic barrier");
        awaitMain(() -> phase(attempt, Phase.STARTED), "real executor marked attempt started");
        check(HomeActions.busyAttempt() == attempt && ProgressBus.sent(attempt) == sent, "correct lease/admission before cancel");
        check(DailyCleaning.available(app, DailyCleaning.day()) == !(automatic && sent), "Warsaw quota matches send only");
        AtomicInteger terminalTitles = watchTerminal();
        main(() -> click(R.id.cancel_attempt));
        main(() -> {
            check(shown(R.id.call_status_content) && !shown(R.id.menu_content) && title(R.string.cancelling_attempt),
                    "cancelling screen stays visible while transport is held");
            check(!screen.findViewById(R.id.cancel_attempt).isEnabled() && phase(attempt, Phase.CANCELLING)
                    && running(screen) && HomeActions.busyAttempt() == attempt && terminalTitles.get() == 0,
                    "cancellation cannot release the screen or lease early");
        });
        long released = SystemClock.uptimeMillis();
        wire.release.countDown();
        await(() -> !HomeActions.busy(), "worker released its lease");
        awaitMain(() -> phase(attempt, Phase.CANCELLED), "attempt reached terminal cancellation");
        check(wire.opens.get() == 1 && wire.writes() == (sent ? 1 : 0) && wire.workerDisconnects.get() == 1,
                "one transport, no retry and one worker cleanup");
        if (closes) {
            SystemClock.sleep(3000);
            i.waitForIdleSync();
            String display = onMainValue(() -> "destroyed=" + screen.isDestroyed() + ", finishing=" + screen.isFinishing()
                    + ", focused=" + screen.hasWindowFocus() + ", menu=" + shown(R.id.menu_content)
                    + ", running=" + running(screen));
            report(evidence(scenario, wire, terminalTitles, display, released));
            check(onMain(() -> (screen.isFinishing() || screen.isDestroyed()) && !screen.hasWindowFocus()
                    && !running(screen)) && terminalTitles.get() == 1,
                    "automatic cancellation ends once and closes its own screen");
        } else {
            // The feedback has expired by four seconds, including scheduling tolerance.
            SystemClock.sleep(3950);
            i.waitForIdleSync();
            boolean stuck = onMain(() -> running(screen));
            boolean menu = onMain(() -> shown(R.id.menu_content));
            boolean cancelling = onMain(() -> title(R.string.cancelling_attempt) && shown(R.id.call_status_content));
            back();
            String back = onMain(() -> screen.isDestroyed() || screen.isFinishing()) ? "closed" : "not closed";
            report(evidence(scenario, wire, terminalTitles, "running=" + stuck + ", menu=" + menu
                    + ", cancelling=" + cancelling + ", Back=" + back
                    + ", runningAfterBack=" + onMain(() -> running(screen)), released));
            check(!stuck && menu && !cancelling && back.equals("closed") && terminalTitles.get() == 1,
                    "cancellation over an open menu must end once, return to menu, and allow system Back");
        }
        check(DailyCleaning.available(app, DailyCleaning.day()) == !(automatic && sent),
                "cancellation must not consume unsent quota or undo a sent reservation");
    }

    private void alreadyCleaned() {
        Wire prior = arm(false, Barrier.BEFORE_RESPONSE);
        long oldAttempt = startTile(R.id.full_cleaning_button);
        waitFor(prior.arrived, "first worker waiting for response");
        awaitMain(() -> phase(oldAttempt, Phase.STARTED), "first attempt started");
        AtomicInteger terminalTitles = watchTerminal();
        RoutineExecution.Presentation oldListener = onMainValue(() -> presentation(screen));
        main(() -> {
            prior.release.countDown();
            // The normal outcome is posted but cannot be delivered during the same user event.
            await(() -> !HomeActions.busy(), "worker cleaned before cancel event");
            click(R.id.cancel_attempt);
            check(!running(screen) && title(R.string.attempt_command_sent) && terminalTitles.get() == 1,
                    "already-cleaned cancellation reports its terminal result synchronously");
            oldListener.cancelled();
            check(terminalTitles.get() == 1, "duplicate terminal delivery is inert on the same screen");
        });
        back(); // User may dismiss terminal feedback before the five- or 2.5-second timers.
        awaitMain(() -> shown(R.id.menu_content), "Back dismisses completed cancellation to menu");
        Wire newer = arm(true, Barrier.BEFORE_RESPONSE);
        long newAttempt = startTile(R.id.full_mop_button);
        waitFor(newer.arrived, "new Mop handoff");
        main(() -> {
            check(running(screen) && HomeActions.busyAttempt() == newAttempt && newAttempt != oldAttempt,
                    "new attempt owns presentation and transport");
            oldListener.cancelling();
            oldListener.cancelled();
            oldListener.result(new RoutineOutcome(oldAttempt, RoutineExecution.Mode.MANUAL_CLEANING,
                    RoborockClient.Result.ACCEPTED, Phase.SUCCEEDED, Reason.NONE, true));
            check(running(screen) && title(R.string.mop_starting) && HomeActions.busyAttempt() == newAttempt
                    && phase(newAttempt, Phase.STARTED) && terminalTitles.get() == 1,
                    "late cancelling, cancelled and result from old execution cannot affect new attempt");
            click(R.id.cancel_attempt);
        });
        newer.release.countDown();
        awaitMain(() -> phase(newAttempt, Phase.CANCELLED) && !running(screen), "new attempt finishes its own cancellation");
        check(prior.writes() == 1 && newer.writes() == 1, "neither accepted command is replayed");
    }

    private void destroyedWhileCancelling() {
        Wire wire = arm(false, Barrier.BEFORE_RESPONSE);
        long attempt = startTile(R.id.full_cleaning_button);
        waitFor(wire.arrived, "worker waiting for response");
        AtomicInteger terminalTitles = watchTerminal();
        main(() -> {
            click(R.id.cancel_attempt);
            screen.finish();
        });
        awaitMain(screen::isDestroyed, "Activity genuinely destroyed during transport cleanup");
        check(HomeActions.busyAttempt() == attempt && wire.workerDisconnects.get() == 0,
                "Activity death does not release the active transport");
        wire.release.countDown();
        awaitMain(() -> phase(attempt, Phase.CANCELLED), "detached attempt still finalizes");
        check(!HomeActions.busy() && wire.writes() == 1 && wire.workerDisconnects.get() == 1
                && terminalTitles.get() == 0, "destroyed screen cannot receive a late terminal update");
        screen = null;
        main(() -> check(HomeActions.visibleActivity() == null, "destroyed Activity was not reopened"));
    }

    private Wire arm(boolean mop, Barrier barrier) {
        Wire next = new Wire(mop, barrier);
        expected.set(next);
        return next;
    }

    private void disarm() {
        Wire wire = expected.getAndSet(null);
        if (wire != null) wire.release.countDown();
    }

    private void openMenu() {
        screen = (MainActivity) i.startActivitySync(new Intent(app, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        awaitMain(() -> shown(R.id.menu_content) && screen.hasWindowFocus(), "manual menu ready");
    }

    private long startTile(int tile) {
        if (screen == null) openMenu();
        return onMainValue(() -> {
            click(tile);
            return HomeActions.busyAttempt();
        });
    }

    private long startAutomatic() {
        long attempt = onMainValue(() -> {
            long id = ProgressBus.request(app, Kind.CLEANING);
            long day = DailyCleaning.day();
            ProgressBus.reserveWith(id, () -> DailyCleaning.reserveAtSend(app, day, DailyCleaning::day),
                    ProgressBus.ReservationPolicy.SEND_ONLY);
            HomeActions.dispatchReserved(app, HomeAction.CLEANING, id);
            return id;
        });
        // The real dispatch opens MainActivity; its visible registration follows onCreate.
        awaitMain(() -> HomeActions.visibleActivity() != null, "background automatic dispatch presented");
        screen = onMainValue(HomeActions::visibleActivity);
        return attempt;
    }

    private AtomicInteger watchTerminal() {
        AtomicInteger hits = new AtomicInteger();
        main(() -> ((TextView) screen.findViewById(R.id.status_title)).addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.toString().equals(app.getString(R.string.attempt_command_sent))
                        || s.toString().equals(app.getString(R.string.attempt_cancelled))) hits.incrementAndGet();
            }
            @Override public void afterTextChanged(Editable s) { }
        }));
        return hits;
    }

    private void click(int view) {
        View target = screen.findViewById(view);
        check(target.isShown() && target.isEnabled() && target.performClick(), "visible action control handled click");
    }
    private void back() {
        if (onMain(() -> screen.hasWindowFocus())) i.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK);
        i.waitForIdleSync();
    }
    private boolean shown(int view) { return screen.findViewById(view).isShown(); }
    private boolean title(int res) {
        return app.getString(res).contentEquals(((TextView) screen.findViewById(R.id.status_title)).getText());
    }
    private static boolean phase(long attempt, Phase phase) {
        return ProgressBus.snapshot().stream().anyMatch(s -> s.id() == attempt && s.phase() == phase);
    }
    private static boolean running(MainActivity activity) {
        return (Boolean) field(MainActivity.class, "actionRunning", activity);
    }
    private static RoutineExecution.Presentation presentation(MainActivity activity) {
        return (RoutineExecution.Presentation) field(RoutineExecution.class, "presentation",
                field(MainActivity.class, "routineExecution", activity));
    }
    private static Object field(Class<?> owner, String name, Object instance) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(instance);
        } catch (ReflectiveOperationException error) { throw new AssertionError(name, error); }
    }

    private void main(Runnable work) {
        AtomicReference<Throwable> failure = new AtomicReference<>();
        i.runOnMainSync(() -> {
            try { work.run(); }
            catch (Throwable problem) { failure.set(problem); }
        });
        if (failure.get() instanceof AssertionError assertion) throw assertion;
        if (failure.get() != null) throw new AssertionError(failure.get());
    }
    private <T> T onMainValue(java.util.function.Supplier<T> read) {
        AtomicReference<T> result = new AtomicReference<>();
        main(() -> result.set(read.get()));
        return result.get();
    }
    private boolean onMain(BooleanSupplier test) { return onMainValue(test::getAsBoolean); }
    private void awaitMain(BooleanSupplier test, String label) { await(() -> onMain(test), label); }
    private static void await(BooleanSupplier test, String label) {
        long deadline = SystemClock.uptimeMillis() + 5000;
        while (!test.getAsBoolean()) {
            check(SystemClock.uptimeMillis() < deadline, label);
            SystemClock.sleep(15);
        }
    }
    private static void waitFor(CountDownLatch latch, String label) {
        try { check(latch.await(8, TimeUnit.SECONDS), label); }
        catch (InterruptedException error) { Thread.currentThread().interrupt(); throw new AssertionError(label, error); }
    }
    private void report(String message) {
        Bundle result = new Bundle();
        result.putString("robocancel", message);
        i.sendStatus(0, result);
    }
    private static String evidence(String name, Wire wire, AtomicInteger terminal, String display, long released) {
        return name + ": busy=" + HomeActions.busy() + ", opens=" + wire.opens.get() + ", sends=" + wire.writes()
                + ", workerCleanup=" + wire.workerDisconnects.get() + ", terminalDisplays=" + terminal.get()
                + ", " + display + ", elapsedMs=" + (SystemClock.uptimeMillis() - released);
    }
    private static void check(boolean value, String label) {
        if (!value) throw new AssertionError(label);
    }

    private static final class Wire {
        final CountDownLatch arrived = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        final AtomicInteger opens = new AtomicInteger();
        final AtomicInteger workerDisconnects = new AtomicInteger();
        final boolean mop;
        final Barrier barrier;
        volatile RoborockChecks.FakeConnection connection;
        Wire(boolean mop, Barrier barrier) { this.mop = mop; this.barrier = barrier; }

        boolean accepts(URL url) {
            return "api-eu.roborock.com".equals(url.getHost())
                    && (mop ? "/user/scene/8/execute" : "/user/scene/7/execute").equals(url.getPath());
        }
        URLConnection open(URL url) throws IOException {
            if (opens.incrementAndGet() != 1) throw new IOException("unexpected second attempt");
            Thread worker = Thread.currentThread();
            connection = new RoborockChecks.FakeConnection(url) {
                @Override public void disconnect() {
                    if (Thread.currentThread() == worker) workerDisconnects.incrementAndGet();
                    super.disconnect();
                }
            };
            if (barrier == Barrier.BEFORE_SEND) pause();
            if (barrier == Barrier.BEFORE_RESPONSE) connection.beforeResponse = this::pause;
            return connection;
        }
        int writes() { return connection == null ? 0 : connection.writes; }
        void pause() { arrived.countDown(); waitFor(release, "release synthetic transport barrier"); }
    }
}
