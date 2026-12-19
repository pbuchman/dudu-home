package com.pbuchman.duduhome.ui;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.Uri;
import com.pbuchman.duduhome.navigation.NavigationStore;
import java.nio.file.Files;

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
            store.save(com.pbuchman.duduhome.navigation.NavigationConfig.empty());
        } finally { file.delete(); i.runOnMainSync(activity::finish); }
    }
    private static void interrupted(Instrumentation i, MainActivity activity, NavigationStore store, java.io.File file) throws Exception {
        var retained = store.load().serialize();
        var tasks = new java.util.concurrent.LinkedBlockingQueue<Runnable>();
        var feedback = new java.util.ArrayList<Integer>();
        var held = new NavigationPanel(activity, () -> true, null, new com.pbuchman.duduhome.navigation.MapsLauncher(activity),
                tasks::add, feedback::add);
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
