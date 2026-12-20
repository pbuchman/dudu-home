package com.pbuchman.duduhome.ui;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.Uri;
import android.os.Bundle;
import com.pbuchman.duduhome.R;
import com.pbuchman.duduhome.automation.HomeActions;
import com.pbuchman.duduhome.navigation.MapsLauncher;
import com.pbuchman.duduhome.navigation.NavigationConfig;
import com.pbuchman.duduhome.navigation.NavigationStore;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

/** Tests document result handling with local synthetic data; called behind the emulator guard. */
public final class NavigationImportChecks {
    public static void run(Instrumentation i) throws Exception {
        MainActivity activity = (MainActivity) i.startActivitySync(new Intent(i.getTargetContext(), MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        NavigationPanel panel = new NavigationPanel(activity, () -> true, null);
        NavigationStore store = new NavigationStore(activity);
        String before = store.load().serialize();
        IntentFilter documents = new IntentFilter(Intent.ACTION_OPEN_DOCUMENT);
        documents.addCategory(Intent.CATEGORY_OPENABLE);
        documents.addDataType("*/*");
        Instrumentation.ActivityMonitor chooser = i.addMonitor(documents,
                new Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null), true);
        i.runOnMainSync(panel::pick);
        i.waitForIdleSync();
        require(chooser.getHits() == 1, "system document picker requested once");
        i.removeMonitor(chooser);
        i.runOnMainSync(() -> panel.result(201, Activity.RESULT_CANCELED, null));
        require(!panel.busy() && store.load().serialize().equals(before), "cancel keeps destinations");
        java.io.File file = new java.io.File(activity.getCacheDir(), "navigation-test-input");
        try {
            Files.write(file.toPath(), "invalid".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            deliver(i, panel, file);
            require(store.load().serialize().equals(before), "bad document keeps destinations");
            Files.write(file.toPath(), ("{\"schema_version\":1,\"slots\":[{\"slot\":3,\"destination\":{"
                    + "\"label\":\"Fixture C\",\"icon\":\"pin\",\"latitude\":0,\"longitude\":0}}]}").getBytes(java.nio.charset.StandardCharsets.UTF_8));
            deliver(i, panel, file);
            require(store.load().destination(2).label().equals("Fixture C") && store.load().destination(0) == null,
                    "selected document replaces slots atomically");
            interrupted(i, activity, store, file);
            lifecycle(i, activity, store);
        } finally {
            store.save(NavigationConfig.parse(before));
            file.delete();
            i.runOnMainSync(activity::finish);
        }
    }
    private static void interrupted(Instrumentation i, MainActivity activity, NavigationStore store, java.io.File file) throws Exception {
        var retained = store.load().serialize();
        var tasks = new java.util.concurrent.LinkedBlockingQueue<Runnable>();
        var feedback = new java.util.ArrayList<Integer>();
        var held = new NavigationPanel(activity, () -> true, null, new MapsLauncher(activity),
                tasks::add, ignored -> { });
        var outline = new android.os.Bundle();
        Files.write(file.toPath(), document("Old fixture").getBytes(java.nio.charset.StandardCharsets.UTF_8));
        i.runOnMainSync(() -> {
            held.result(201, Activity.RESULT_OK, new Intent().setData(Uri.fromFile(file)));
            require(held.busy(), "read is held before it can commit");
            held.saveState(outline);
            held.destroy();
        });
        require(tasks.size() == 1 && outline.getBoolean("navigation_import_interrupted")
                && outline.keySet().equals(java.util.Set.of("navigation_picker", "navigation_selector", "navigation_import_interrupted")),
                "saved state contains interruption only, no URI or payload");
        require(retained.equals(store.load().serialize()), "stopped read keeps the previous list");
        var fresh = new NavigationPanel(activity, () -> true, outline, new com.pbuchman.duduhome.navigation.MapsLauncher(activity),
                task -> new Thread(task, "synthetic-navigation-document").start(), feedback::add);
        try {
            i.runOnMainSync(() -> { fresh.resumed(); fresh.resumed(); });
            require(feedback.equals(java.util.List.of(com.pbuchman.duduhome.R.string.navigation_import_interrupted)),
                    "recreated reader emits one notice, not one per resume");
            require(retained.equals(store.load().serialize()), "notice neither writes nor reopens the old file");
            java.io.File retry = new java.io.File(activity.getCacheDir(), "navigation-test-retry");
            try {
                Files.write(retry.toPath(), document("New fixture").getBytes(java.nio.charset.StandardCharsets.UTF_8));
                deliver(i, fresh, retry);
                require(store.load().destination(2).label().equals("New fixture"), "fresh file selection replaces the list");
                tasks.remove().run(); i.waitForIdleSync();
                require(store.load().destination(2).label().equals("New fixture"), "late read cannot overwrite a newer choice");
            } finally { retry.delete(); }
        } finally { i.runOnMainSync(fresh::destroy); }
    }
    private enum Case {
        READ_BETWEEN_SAVE_AND_DESTROY, RETURN_TO_SAME_PANEL, READ_BEFORE_SAVE,
        READ_AFTER_DESTROY_AND_RETRY, SUPERSEDED_READ, CANCEL_DOCUMENT, INVALID_DOCUMENT
    }

    /** Controlled panel lifecycle on a real Activity; no simulation of process death. */
    private static void lifecycle(Instrumentation i, MainActivity activity, NavigationStore store) throws Exception {
        var navigationField = MainActivity.class.getDeclaredField("navigation");
        var allowedField = NavigationPanel.class.getDeclaredField("allowed");
        navigationField.setAccessible(true);
        allowedField.setAccessible(true);
        var allowed = (BooleanSupplier) allowedField.get(navigationField.get(activity));
        var external = new AtomicInteger();
        var maps = new MapsLauncher(new MapsLauncher.Transport() {
            @Override public boolean available(Intent intent) { external.incrementAndGet(); return false; }
            @Override public void open(Intent intent) { throw new AssertionError("import launched an external activity"); }
        }, () -> { throw new AssertionError("import took navigation priority"); });
        var failures = new ArrayList<String>();
        File first = new File(activity.getCacheDir(), "navigation-first-lifecycle");
        File second = new File(activity.getCacheDir(), "navigation-second-lifecycle");
        try {
            for (Case variant : Case.values()) {
                Files.write(first.toPath(), (variant == Case.INVALID_DOCUMENT ? "invalid" : document("Fixture First"))
                        .getBytes(StandardCharsets.UTF_8));
                Files.write(second.toPath(), document("Fixture Second").getBytes(StandardCharsets.UTF_8));
                store.save(NavigationConfig.parse(document("Fixture Prior")));
                // The runtime predicate must really accept delivery when it sees this menu.
                var admissible = new java.util.concurrent.atomic.AtomicBoolean();
                i.runOnMainSync(() -> admissible.set(allowed.getAsBoolean()));
                require(admissible.get(), "real MainActivity menu permits import fixture");
                try {
                    lifecycleCase(i, activity, store, allowed, maps, variant, first, second);
                    report(i, variant + ": PASS");
                } catch (AssertionError failure) {
                    failures.add(variant + ": " + failure.getMessage());
                }
            }
        } finally {
            first.delete();
            second.delete();
        }
        require(external.get() == 0 && !HomeActions.busy(), "no import executed an action or attempted Maps launch");
        require(failures.isEmpty(), String.join(" | ", failures));
    }

    private static void lifecycleCase(Instrumentation i, MainActivity activity, NavigationStore store,
            BooleanSupplier allowed, MapsLauncher maps, Case variant, File first, File second) throws Exception {
        var old = new Probe(i, activity, allowed, maps, null);
        Probe restored = null;
        var state = new Bundle();
        try {
            if (variant == Case.CANCEL_DOCUMENT) {
                i.runOnMainSync(() -> old.panel.result(201, Activity.RESULT_CANCELED, null));
                old.resumed(); old.resumed();
                require(old.tasks.isEmpty() && savedLabel(store).equals("Fixture Prior") && old.terminal().isEmpty(),
                        "cancel performs no read, write or terminal feedback");
                return;
            }
            old.choose(first);
            require(old.tasks.size() == 1, "selected document has one held read");
            switch (variant) {
                case READ_BETWEEN_SAVE_AND_DESTROY, RETURN_TO_SAME_PANEL, READ_AFTER_DESTROY_AND_RETRY -> {
                    i.runOnMainSync(() -> { old.panel.paused(); old.panel.saveState(state); });
                    require(state.getBoolean("navigation_import_interrupted")
                            && state.keySet().equals(Set.of("navigation_picker", "navigation_selector", "navigation_import_interrupted")),
                            "pending snapshot stores flags only, no URI or contents");
                    require(savedLabel(store).equals("Fixture Prior"), "state save alone does not write");
                    if (variant != Case.READ_AFTER_DESTROY_AND_RETRY) old.release(0);
                    String afterWorker = savedLabel(store);
                    if (variant == Case.RETURN_TO_SAME_PANEL) {
                        var beforeResume = old.terminal();
                        old.resumed(); old.resumed();
                        report(i, variant + ": afterSavedRead=" + afterWorker + ", afterResume=" + savedLabel(store)
                                + ", terminalBeforeResume=" + beforeResume.size() + ", terminalAfter=" + old.terminal().size());
                        require(afterWorker.equals("Fixture Prior") && beforeResume.isEmpty(),
                                "same Activity must not commit or show a result before resume");
                        require(savedLabel(store).equals("Fixture First") && old.terminal().equals(List.of(R.string.navigation_imported)),
                                "same Activity commits on resume and emits successful feedback once");
                    } else {
                        old.destroy();
                        restored = new Probe(i, activity, allowed, maps, state);
                        restored.resumed(); restored.resumed();
                        if (variant == Case.READ_BETWEEN_SAVE_AND_DESTROY) {
                            report(i, variant + ": afterSavedRead=" + afterWorker + ", restored=" + savedLabel(store)
                                    + ", interruptions=" + restored.terminal().stream()
                                    .filter(event -> event == R.string.navigation_import_interrupted).count());
                            require(afterWorker.equals("Fixture Prior") && savedLabel(store).equals("Fixture Prior"),
                                    "cannot persist a new list and also restore an interrupted notice");
                            require(restored.terminal().equals(List.of(R.string.navigation_import_interrupted))
                                    && old.terminal().isEmpty(), "restored panel emits one honest interruption only");
                        } else {
                            restored.choose(second);
                            restored.release(0);
                            old.release(0);
                            restored.resumed();
                            require(savedLabel(store).equals("Fixture Second"), "late destroyed read cannot overwrite retry");
                            require(restored.terminal().equals(List.of(R.string.navigation_import_interrupted, R.string.navigation_imported))
                                    && old.terminal().isEmpty(), "destroyed attempt is silent; one interruption and one retry success");
                        }
                    }
                }
                case READ_BEFORE_SAVE -> {
                    old.release(0);
                    require(savedLabel(store).equals("Fixture First"), "read before save writes once");
                    i.runOnMainSync(() -> { old.panel.paused(); old.panel.saveState(state); });
                    require(!state.getBoolean("navigation_import_interrupted"), "completed write is not saved as pending");
                    old.destroy();
                    restored = new Probe(i, activity, allowed, maps, state);
                    restored.resumed(); restored.resumed();
                    require(savedLabel(store).equals("Fixture First") && restored.terminal().isEmpty(), "completed write survives without an interruption");
                    require(old.terminal().equals(List.of(R.string.navigation_imported)), "completed write emits one success");
                }
                case SUPERSEDED_READ -> {
                    old.choose(second);
                    require(old.tasks.size() == 2, "two synthetic result deliveries captured");
                    old.release(1);
                    require(savedLabel(store).equals("Fixture Second"), "newer result writes first");
                    old.release(0);
                    old.resumed(); old.resumed();
                    report(i, variant + ": afterLate=" + savedLabel(store) + ", terminal=" + old.terminal().size());
                    require(savedLabel(store).equals("Fixture Second"), "an older result cannot overwrite the latest result");
                    require(old.terminal().equals(List.of(R.string.navigation_imported)), "no duplicate or stale result message");
                }
                case INVALID_DOCUMENT -> {
                    old.release(0);
                    old.resumed(); old.resumed();
                    require(savedLabel(store).equals("Fixture Prior"), "invalid input keeps the prior list");
                    require(old.terminal().equals(List.of(R.string.navigation_import_failed)), "invalid input emits exactly one failure");
                }
                default -> throw new AssertionError(variant);
            }
        } finally {
            old.destroy();
            if (restored != null) restored.destroy();
        }
    }

    private static String savedLabel(NavigationStore store) throws Exception {
        return store.load().destination(2).label();
    }

    private static void report(Instrumentation i, String message) {
        Bundle result = new Bundle();
        result.putString("navigationImport", message);
        i.sendStatus(0, result);
    }

    private static final class Probe {
        final Instrumentation i;
        final NavigationPanel panel;
        final List<Runnable> tasks = new ArrayList<>();
        final List<Integer> feedback = new ArrayList<>();
        Probe(Instrumentation i, Activity activity, BooleanSupplier allowed, MapsLauncher maps, Bundle state) {
            this.i = i;
            panel = new NavigationPanel(activity, allowed, state, maps, tasks::add, feedback::add);
        }
        void choose(File file) {
            i.runOnMainSync(() -> panel.result(201, Activity.RESULT_OK, new Intent().setData(Uri.fromFile(file))));
        }
        void release(int index) {
            tasks.remove(index).run();
            i.waitForIdleSync();
        }
        void resumed() { i.runOnMainSync(panel::resumed); }
        void destroy() { i.runOnMainSync(panel::destroy); }
        List<Integer> terminal() {
            return feedback.stream().filter(event -> event != R.string.navigation_loading)
                    .collect(java.util.stream.Collectors.toList());
        }
    }

    private static String document(String label) {
        return "{\"schema_version\":1,\"slots\":[{\"slot\":3,\"destination\":{\"label\":\"" + label
                + "\",\"icon\":\"pin\",\"latitude\":0,\"longitude\":0}}]}";
    }
    private static void deliver(Instrumentation i, NavigationPanel panel, java.io.File file) throws Exception {
        i.runOnMainSync(() -> panel.result(201, Activity.RESULT_OK, new Intent().setData(Uri.fromFile(file))));
        long end = android.os.SystemClock.elapsedRealtime() + 5000;
        boolean[] busy = {true};
        do {
            i.waitForIdleSync(); i.runOnMainSync(() -> busy[0] = panel.busy());
            if (busy[0]) android.os.SystemClock.sleep(25);
        } while (busy[0] && android.os.SystemClock.elapsedRealtime() < end);
        require(!busy[0], "document read completes");
    }
    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
