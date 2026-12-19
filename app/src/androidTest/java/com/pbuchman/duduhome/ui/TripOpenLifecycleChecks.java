package com.pbuchman.duduhome.ui;

import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import com.pbuchman.duduhome.R;
import com.pbuchman.duduhome.automation.HomeActions;
import com.pbuchman.duduhome.location.HomeMonitorService;
import com.pbuchman.duduhome.trip.TripController;

/** Passive-screen lifecycle fixtures: no GPS, phone, routines or external apps. */
public final class TripOpenLifecycleChecks {
    private TripOpenLifecycleChecks() { }
    public static void run(Instrumentation i) {
        Context c = i.getTargetContext();
        need(!HomeMonitorService.ready(c), "test requires disabled GPS monitor");
        var controller = TripController.get(c);
        var before = controller.snapshot();
        MainActivity original = (MainActivity)i.startActivitySync(new Intent(c, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        var monitor = i.addMonitor(TripActivity.class.getName(), null, false);
        boolean[] protectedWork = {false};
        MainActivity[] current = {original};
        try {
            i.runOnMainSync(() -> {
                need(com.pbuchman.duduhome.SyntheticActionLock.begin(), "lock held by synthetic existing action");
                protectedWork[0] = true;
                original.findViewById(R.id.where_am_i_button).performClick();
                need(flag(original, "openTripPending"), "manual passive request waits behind active action");
                original.recreate();
            });
            long deadline = SystemClock.uptimeMillis() + 5000;
            while (current[0] == original && SystemClock.uptimeMillis() < deadline) {
                i.runOnMainSync(() -> {
                    var visible = HomeActions.visibleActivity();
                    if (visible != null && visible != original && flag(visible, "resumed")) current[0] = visible;
                });
                if (current[0] == original) SystemClock.sleep(25);
            }
            need(current[0] != original, "platform recreated MainActivity while passive request was pending");
            MainActivity menu = current[0];
            android.net.ConnectivityManager.NetworkCallback[] network = {null};
            i.runOnMainSync(() -> {
                need(flag(menu, "openTripPending") && monitor.getHits() == 0, "recreation keeps the pending state, not the action");
                network[0] = (android.net.ConnectivityManager.NetworkCallback)value(value(menu, "navigation"), "networkCallback");
                need(network[0] != null, "resumed menu observes default network availability");
                network[0].onLost(null);
                network[0].onAvailable(null);
                invoke(menu, "showRoborockSetup", new Class<?>[]{boolean.class}, false);
                com.pbuchman.duduhome.SyntheticActionLock.end(); protectedWork[0] = false;
            });
            i.waitForIdleSync();
            need(monitor.getHits() == 0, "form continues to block passive opening after actual cleanup");
            i.runOnMainSync(() -> menu.findViewById(R.id.cancel_roborock_button).performClick());
            TripActivity opened = (TripActivity)i.waitForMonitorWithTimeout(monitor, 5000);
            need(opened != null && monitor.getHits() == 1, "leaving the form opens one restored passive screen");
            i.runOnMainSync(() -> opened.findViewById(R.id.trip_back).performClick());
            i.waitForIdleSync();
            Intent trip = TripPresentation.open(c);
            var nextMonitor = i.addMonitor(TripActivity.class.getName(), null, false);
            try {
                i.runOnMainSync(() -> { menu.onNewIntent(trip); menu.onNewIntent(trip); });
                TripActivity again = (TripActivity)i.waitForMonitorWithTimeout(nextMonitor, 5000);
                need(again != null && nextMonitor.getHits() == 1, "new notification opens once, duplicate delivery is inert");
                i.waitForIdleSync();
                var resumeMonitor = i.addMonitor(TripActivity.class.getName(), null, false);
                try {
                    i.runOnMainSync(() -> {
                        need(!flag(menu, "resumed"), "MainActivity really paused behind the passive view");
                        need(value(value(menu, "navigation"), "networkCallback") == null, "paused menu unsubscribes its network callback");
                        network[0].onCapabilitiesChanged(null, new android.net.NetworkCapabilities());
                        menu.onNewIntent(trip);
                        need(!flag(menu, "openTripPending"), "old delivered Intent cannot recreate work behind the passive view");
                        menu.onNewIntent(TripPresentation.open(c));
                        need(flag(menu, "openTripPending"), "new passive request can wait across a pause");
                        var handler = (android.os.Handler) value(menu, "tripHandler");
                        if (android.os.Build.VERSION.SDK_INT >= 29)
                            need(!handler.hasCallbacks((Runnable) value(menu, "openTripWhenReady")), "paused screen does not poll");
                    });
                    i.waitForIdleSync();
                    need(resumeMonitor.getHits() == 0, "paused pending request cannot open on top");
                    i.runOnMainSync(again::finish);
                    TripActivity resumed = (TripActivity)i.waitForMonitorWithTimeout(resumeMonitor, 5000);
                    need(resumed != null && resumeMonitor.getHits() == 1, "resume rechecks availability exactly once");
                    i.runOnMainSync(resumed::finish);
                    i.waitForIdleSync();
                } finally { i.removeMonitor(resumeMonitor); }
            } finally { i.removeMonitor(nextMonitor); }
            i.runOnMainSync(() -> {
                var foreign = new Bundle(); foreign.putString("trip_open_process", "synthetic-other-process");
                invoke(menu, "restoreTripRequest", new Class<?>[]{Bundle.class}, foreign);
                need(!flag(menu, "openTripPending"), "restoring a past process does not replay the retained Intent");
            });
            var after = controller.snapshot();
            need(after.generation() == before.generation() && after.active() == before.active()
                    && after.millis() == before.millis() && after.meters() == before.meters(),
                    "passive opening never changes trip state or GPS totals");
            i.runOnMainSync(() -> {
                need(com.pbuchman.duduhome.SyntheticActionLock.begin(), "protect independent fake action while testing Back");
                protectedWork[0] = true;
                menu.onNewIntent(TripPresentation.open(c));
                need(flag(menu, "openTripPending"), "a pending request exists before closing the menu");
                menu.onBackPressed();
                need(menu.isFinishing() && !flag(menu, "openTripPending") && HomeActions.busy(),
                        "Back discards only the passive request, not the running action");
                com.pbuchman.duduhome.SyntheticActionLock.end(); protectedWork[0] = false;
            });
        } finally {
            i.removeMonitor(monitor);
            i.runOnMainSync(() -> {
                if (protectedWork[0]) com.pbuchman.duduhome.SyntheticActionLock.end();
                if (!current[0].isDestroyed()) current[0].finish();
            });
            i.waitForIdleSync();
        }
    }
    private static boolean flag(MainActivity menu, String name) { return (boolean) value(menu, name); }
    private static Object value(Object owner, String name) {
        try { var field = owner.getClass().getDeclaredField(name); field.setAccessible(true); return field.get(owner); }
        catch (ReflectiveOperationException e) { throw new AssertionError(name, e); }
    }
    private static void invoke(MainActivity menu, String name, Class<?>[] params, Object... args) {
        try { var method = MainActivity.class.getDeclaredMethod(name, params); method.setAccessible(true); method.invoke(menu, args); }
        catch (ReflectiveOperationException e) { throw new AssertionError(name, e); }
    }
    private static void need(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
