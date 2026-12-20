package com.pbuchman.duduhome;
import com.pbuchman.duduhome.roborock.RoborockChecks;

import com.pbuchman.duduhome.R;
import com.pbuchman.duduhome.automation.HomeActions;
import com.pbuchman.duduhome.automation.HomeEvent;
import com.pbuchman.duduhome.gate.GateCallCoordinator;
import com.pbuchman.duduhome.gate.GateCallState;
import com.pbuchman.duduhome.gate.GateError;
import com.pbuchman.duduhome.gate.GateNumberStore;
import com.pbuchman.duduhome.ui.MainActivity;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.widget.EditText;
import java.io.PrintWriter;
import java.io.StringWriter;

/** Dependency-free checks. Refuses to run on a physical radio. */
public final class SafetyChecks extends Instrumentation {
    private boolean national, tripSession, windowLayouts;
    private String gallery;
    private String tripOverlay;
    private Bundle arguments;
    @Override public void onCreate(Bundle arguments) { super.onCreate(arguments); this.arguments=arguments; windowLayouts="true".equals(arguments.getString("windowLayouts")); tripSession="true".equals(arguments.getString("tripSession")); tripOverlay=arguments.getString("tripOverlay"); gallery = arguments.getString("gallery"); national = "true".equals(arguments.getString("national")); start(); }

    @Override public void onStart() {
        Bundle result = new Bundle();
        try {
            require(Build.HARDWARE.contains("ranchu") || Build.HARDWARE.contains("goldfish"),
                    "Emulator only: refusing to touch physical device settings");
            if ("true".equals(arguments.getString("passiveWindow"))) {
                com.pbuchman.duduhome.ui.PassiveWindowChecks.run(this);
                result.putString("result", "PASS: focused import and passive trip controls on a compact window; no external actions");
                finish(Activity.RESULT_OK, result); return;
            }
            if ("true".equals(arguments.getString("tripMarquee"))) {
                boolean moving = TripMarqueeChecks.run(this, arguments);
                result.putString("result", moving
                        ? "PASS: focused trip marquee; native motion across 500ms renders, looping and touch"
                        : "PASS: focused trip marquee; the fitting continuation stays static and opens Trip when tapped");
                finish(Activity.RESULT_OK, result); return;
            }
            if (windowLayouts) {
                com.pbuchman.duduhome.ui.WindowLayoutChecks.run(this);
                result.putString("result", "PASS: responsive native windows and synthetic progress/street rendering; no GPS or external actions");
                finish(Activity.RESULT_OK, result); return;
            }
            if (tripSession) {
                com.pbuchman.duduhome.trip.TripChecks.run(this);
                result.putString("result", "PASS: focused trip session migration, clocks, persistence, stale reset work and save failures; no external actions");
                finish(Activity.RESULT_OK, result); return;
            }
            if (tripOverlay != null) {
                TripOverlayChecks.run(this,tripOverlay);
                result.putString("result", "PASS: focused trip overlay " + tripOverlay + "; synthetic state only, no GPS or external actions");
                finish(Activity.RESULT_OK, result); return;
            }
            if (national) {
                result.putString("result", "PASS: " + com.pbuchman.duduhome.trip.NationalMapChecks.run(this));
                finish(Activity.RESULT_OK, result); return;
            }
            if ("true".equals(gallery) || "release".equals(gallery)) {
                if ("release".equals(gallery)) GalleryReleaseChecks.run(this);
                else GalleryChecks.run(this);
                result.putString("result", "PASS: synthetic gallery captured, no external actions");
                finish(Activity.RESULT_OK, result); return;
            }
            if ("true".equals(arguments.getString("navigationImport"))) {
                GateNumberStore fixture = new GateNumberStore(getTargetContext());
                require(fixture.read() == null && fixture.save("000000000"), "fresh synthetic navigation fixture");
                com.pbuchman.duduhome.ui.NavigationImportChecks.run(this);
                result.putString("result", "PASS: navigation import storage and lifecycle feedback");
                finish(Activity.RESULT_OK, result); return;
            }
            if ("true".equals(arguments.getString("roborockCancellation"))) {
                com.pbuchman.duduhome.roborock.RoborockCancellationUiChecks.run(this);
                result.putString("result", "PASS: real Activity Roborock cancellation with in-memory HTTPS");
                finish(Activity.RESULT_OK, result); return;
            }
            ActionLeaseChecks.run();
            SharedPreferences prefs = getTargetContext().getSharedPreferences("gate_settings", 0);
            require(prefs.edit().clear().commit(), "clear test settings");
            GateNumberStore store = new GateNumberStore(getTargetContext());
            require(store.read() == null, "missing configuration");
            require(GateNumberStore.normalize("bad") == null, "reject invalid number");
            require(!store.save("bad"), "do not persist invalid number");
            Intent launch = new Intent(getTargetContext(), MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            Activity screen = startActivitySync(launch);
            runOnMainSync(() -> {
                ((EditText) screen.findViewById(R.id.gate_number_input)).setText("000000000");
                screen.findViewById(R.id.save_number_button).performClick();
            });
            waitForIdleSync();
            require("000000000".equals(store.read()), "UI saved synthetic number");
            require(!prefs.contains("last_dial_started_at"), "saving must never reserve a dial");
            require(store.reserveDial() == GateNumberStore.DialReservation.COOLDOWN, "configuration cooldown");
            require(screen.findViewById(R.id.menu_content).getVisibility() == android.view.View.VISIBLE,
                    "saving returns to menu");
            require(!HomeActions.consume(new Intent(HomeActions.ACTION).putExtra("request_token", "forged")),
                    "external intent cannot request a call");
            require(!HomeActions.callsGate(HomeEvent.OUTBOUND_CHECKPOINT), "vacuum checkpoint never calls gate");
            runOnMainSync(() -> screen.findViewById(R.id.open_gate_button).performClick());
            require(!prefs.contains("last_dial_started_at"), "manual request blocked during setup cooldown");
            runOnMainSync(screen::finish);
            prefs.edit().remove("configured_at").commit();
            require(store.reserveDial() == GateNumberStore.DialReservation.RESERVED, "first reservation");
            require(store.reserveDial() == GateNumberStore.DialReservation.COOLDOWN, "duplicate blocked");
            require(new GateNumberStore(getTargetContext()).cooldownRemainingMillis() > 0,
                    "reservation survives store recreation");
            prefs.edit().putLong("last_dial_started_at", System.currentTimeMillis() + 10000).commit();
            require(store.reserveDial() == GateNumberStore.DialReservation.COOLDOWN, "clock rollback blocked");
            prefs.edit().putLong("last_dial_started_at", System.currentTimeMillis() - 61000).commit();
            require(store.reserveDial() == GateNumberStore.DialReservation.RESERVED, "expired reservation");
            // No private SYU service exists on this emulator: exercising error UI cannot dial.
            prefs.edit().remove("last_dial_started_at").commit();
            Activity manual = startActivitySync(launch);
            require(manual.findViewById(R.id.menu_content).getVisibility() == android.view.View.VISIBLE,
                    "launcher opens menu, not call");
            runOnMainSync(() -> manual.findViewById(R.id.open_gate_button).performClick());
            android.os.SystemClock.sleep(4000);
            require(manual.findViewById(R.id.error_actions).getVisibility() == android.view.View.VISIBLE, "manual error visible");
            runOnMainSync(() -> manual.findViewById(R.id.close_button).performClick());
            require(manual.findViewById(R.id.menu_content).getVisibility() == android.view.View.VISIBLE, "manual error close returns to menu");
            runOnMainSync(() -> ((MainActivity) manual).automaticAction());
            android.os.SystemClock.sleep(4000);
            require(manual.findViewById(R.id.error_actions).getVisibility() == android.view.View.VISIBLE, "automatic error visible");
            runOnMainSync(() -> manual.findViewById(R.id.close_button).performClick());
            require(manual.findViewById(R.id.menu_content).getVisibility() == android.view.View.VISIBLE, "automatic action preserves open menu");
            runOnMainSync(manual::finish);
            require(com.pbuchman.duduhome.SyntheticActionLock.begin(), "reserve shared gate lease");
            java.util.concurrent.CountDownLatch cleaned = new java.util.concurrent.CountDownLatch(1);
            GateCallCoordinator closed = new GateCallCoordinator(getTargetContext(), "000000000", store,
                    new GateCallCoordinator.Listener() {
                        @Override public void onStateChanged(GateCallState s, String title, String description) { }
                        @Override public void onSuccess() { }
                        @Override public void onError(GateError error, String detail) { }
                        @Override public void onFinished() { com.pbuchman.duduhome.SyntheticActionLock.end(); cleaned.countDown(); }
                    });
            closed.start(); closed.close();
            require(cleaned.await(5, java.util.concurrent.TimeUnit.SECONDS) && !HomeActions.busy(),
                    "lifecycle close releases shared lease only after cleanup");
            RoborockChecks.run(this);
            AutomaticCleaningUiChecks.run(this);
            MapsChecks.run(this);
            NavigationChecks.run(this);
            SpotifyChecks.run();
            MonitorCycleChecks.run(this);
            com.pbuchman.duduhome.location.GpsStartupArchiveChecks.run(this);
            DepartureCycleChecks.run(this);
            GatePriorityChecks.run(this);
            DepartureMediaChecks.run(this);
            NotificationChecks.run(this);
            WakeChecks.run(this);
            ProgressChecks.run(this);
            CancellationChecks.run(this);
            CancellationUiChecks.run(this);
            com.pbuchman.duduhome.trip.TripChecks.run(this);
            TripUiChecks.run(this);
            com.pbuchman.duduhome.ui.TripOpenLifecycleChecks.run(this);
            store.reserveDial();
            com.pbuchman.duduhome.roborock.RoborockCancellationUiChecks.run(this);
            result.putString("result", "PASS: gate safety, Roborock, navigation, progress overlay/menu, no-focus/bounded-touch, compact street rows, cancellation, stale generation, token expiry without dial, bounded diagnostics; no real robot or DUDU IPC");
            finish(Activity.RESULT_OK, result);
        } catch (Throwable error) {
            result.putString("result", "FAIL: " + error.getClass().getSimpleName() + ": " + error.getMessage());
            StringWriter trace = new StringWriter();
            error.printStackTrace(new PrintWriter(trace));
            result.putString("stack", trace.toString());
            finish(Activity.RESULT_CANCELED, result);
        }
    }

    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
