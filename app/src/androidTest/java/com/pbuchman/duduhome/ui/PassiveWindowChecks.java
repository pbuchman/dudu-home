package com.pbuchman.duduhome.ui;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import com.pbuchman.duduhome.R;
import com.pbuchman.duduhome.gate.GateNumberStore;
import com.pbuchman.duduhome.location.HomeMonitorService;

/** A focused real-window check for the changed surfaces. Only called on a guarded emulator. */
public final class PassiveWindowChecks {
    private PassiveWindowChecks() { }
    public static void run(Instrumentation i) throws Exception {
        Context c = i.getTargetContext();
        var configuration = c.getResources().getConfiguration();
        check(configuration.screenHeightDp <= 480 && configuration.fontScale >= 1.99f,
                "expected compact real window with doubled font");
        check(!HomeMonitorService.ready(c) && new GateNumberStore(c).read() == null, "fresh synthetic app data only");
        check(new GateNumberStore(c).save("000000000"), "prepare inert synthetic menu");
        MainActivity menu = (MainActivity)i.startActivitySync(new Intent(c, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        IntentFilter documents = new IntentFilter(Intent.ACTION_OPEN_DOCUMENT);
        documents.addCategory(Intent.CATEGORY_OPENABLE); documents.addDataType("*/*");
        var picker = i.addMonitor(documents, new Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null), true);
        try {
            i.runOnMainSync(() -> menu.findViewById(R.id.settings_button).performClick());
            String label = c.getString(R.string.navigation_import);
            AccessibilityNodeInfo control = null;
            long deadline = SystemClock.uptimeMillis() + 5000;
            while (control == null && SystemClock.uptimeMillis() < deadline) {
                var root = i.getUiAutomation().getRootInActiveWindow();
                if (root != null) {
                    for (var candidate : root.findAccessibilityNodeInfosByText(label)) {
                        if (candidate.isVisibleToUser() && label.contentEquals(candidate.getText())) { control = candidate; break; }
                    }
                    if (control == null) {
                        var list = findScrollable(root);
                        if (list != null) list.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);
                    }
                }
                if (control == null) SystemClock.sleep(120);
            }
            check(control != null, "import setting is reachable in the real scrollable dialog");
            Rect bounds = new Rect(); control.getBoundsInScreen(bounds);
            check(bounds.width() >= dp(c, 48) && bounds.height() >= dp(c, 48), "import control stays readable and tappable");
            long pressed = SystemClock.uptimeMillis();
            for (int action : new int[]{android.view.MotionEvent.ACTION_DOWN, android.view.MotionEvent.ACTION_UP}) {
                var touch = android.view.MotionEvent.obtain(pressed, SystemClock.uptimeMillis(), action,
                        bounds.exactCenterX(), bounds.exactCenterY(), 0);
                try {
                    touch.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);
                    check(i.getUiAutomation().injectInputEvent(touch, true), "dispatch ordinary tap inside real import item");
                } finally { touch.recycle(); }
            }
            deadline = SystemClock.uptimeMillis() + 3000;
            while (picker.getHits() == 0 && SystemClock.uptimeMillis() < deadline) SystemClock.sleep(25);
            check(picker.getHits() == 1, "one explicit picker launch; fixture cancels it without opening a file");
        } finally { i.removeMonitor(picker); }
        i.waitForIdleSync();
        var trip = i.addMonitor(TripActivity.class.getName(), null, false);
        try {
            i.runOnMainSync(() -> menu.findViewById(R.id.where_am_i_button).performClick());
            TripActivity screen = (TripActivity)i.waitForMonitorWithTimeout(trip, 5000);
            check(screen != null, "menu opens passive screen at the large text scale");
            i.waitForIdleSync();
            i.runOnMainSync(() -> {
                View back = screen.findViewById(R.id.trip_back);
                Rect visible = new Rect();
                check(back.getGlobalVisibleRect(visible) && visible.width() == back.getWidth()
                        && visible.height() == back.getHeight() && visible.height() >= dp(c, 48),
                        "passive screen exit is fully visible and tappable");
                back.performClick();
            });
            boolean[] returned = {false};
            long deadline = SystemClock.uptimeMillis() + 4000;
            while (!returned[0] && SystemClock.uptimeMillis() < deadline) {
                i.runOnMainSync(() -> {
                    var foreground = com.pbuchman.duduhome.automation.HomeActions.visibleActivity();
                    returned[0] = foreground != null && foreground.findViewById(R.id.menu_content).isShown()
                            && !com.pbuchman.duduhome.automation.HomeActions.busy();
                });
                if (!returned[0]) SystemClock.sleep(25);
            }
            check(returned[0], "passive exit returns to resumed menu without an action");
        } finally {
            i.removeMonitor(trip);
            i.runOnMainSync(menu::finish);
            i.waitForIdleSync();
        }
        NavigationImportChecks.run(i);
        TripOpenLifecycleChecks.run(i);
    }
    private static AccessibilityNodeInfo findScrollable(AccessibilityNodeInfo node) {
        if (node.isScrollable() && node.isVisibleToUser()) return node;
        for (int n = 0; n < node.getChildCount(); n++) {
            var child = node.getChild(n); if (child == null) continue;
            var found = findScrollable(child); if (found != null) return found;
        }
        return null;
    }
    private static int dp(Context c, int value) { return Math.round(c.getResources().getDisplayMetrics().density * value); }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
