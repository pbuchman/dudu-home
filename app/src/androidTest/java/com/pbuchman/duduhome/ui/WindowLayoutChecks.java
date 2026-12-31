package com.pbuchman.duduhome.ui;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.hardware.display.DisplayManager;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.view.accessibility.AccessibilityNodeInfo;
import com.pbuchman.duduhome.speed.SpeedConnection;
import com.pbuchman.duduhome.R;
import com.pbuchman.duduhome.automation.*;
import com.pbuchman.duduhome.gate.GateNumberStore;
import com.pbuchman.duduhome.location.HomeMonitorService;
import com.pbuchman.duduhome.navigation.*;
import java.io.*;
import org.json.*;
import static com.pbuchman.duduhome.automation.DetectionProgress.*;

/** Actual platform Views/windows with invented text. The guarded runner never requests an action. */
public final class WindowLayoutChecks {
    private final Instrumentation test;
    private final Context target;
    private final JSONArray files = new JSONArray(), dimensions = new JSONArray();
    private WindowLayoutChecks(Instrumentation test) { this.test=test; target=test.getTargetContext(); }
    public static void run(Instrumentation test) throws Exception { new WindowLayoutChecks(test).run(); }
    private void main(Runnable work) {
        java.util.concurrent.atomic.AtomicReference<Throwable> error=new java.util.concurrent.atomic.AtomicReference<>();
        test.runOnMainSync(()->{try{work.run();}catch(Throwable failed){error.set(failed);}});
        if(error.get()!=null)throw new AssertionError(error.get());
        test.waitForIdleSync();
    }
    private final JSONObject trees = new JSONObject();

    // Record only app-owned semantics. Never export editable values or another app's window.
    private JSONObject semantics(AccessibilityNodeInfo node) throws JSONException {
        Rect rect = new Rect();
        node.getBoundsInScreen(rect);
        JSONArray children = new JSONArray();
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null) children.put(semantics(child));
        }
        JSONObject info = new JSONObject().put("role", node.getClassName())
                .put("id", node.getViewIdResourceName()).put("bounds", rect.flattenToString())
                .put("clickable", node.isClickable()).put("focused", node.isFocused())
                .put("enabled", node.isEnabled()).put("children", children);
        if (!node.isEditable() && !node.isPassword()) {
            info.put("text", node.getText()).put("name", node.getContentDescription());
        }
        return info;
    }

    private void shot(String name) throws Exception {
        test.waitForIdleSync(); SystemClock.sleep(200);
        JSONArray roots = new JSONArray();
        for (var window : test.getUiAutomation().getWindows()) {
            var root = window.getRoot();
            if (root != null && target.getPackageName().contentEquals(root.getPackageName())) {
                roots.put(semantics(root));
            }
        }
        trees.put(name, roots);
        Bitmap bitmap=test.getUiAutomation().takeScreenshot(); check(bitmap!=null,"screenshot exists");
        try(var output=new FileOutputStream(new File(target.getExternalFilesDir(null),name+".png"))) {
            bitmap.compress(Bitmap.CompressFormat.PNG,100,output);
        }
        bitmap.recycle(); files.put(name+".png");
    }
    private void allowEmptyPreview(MainActivity screen, int field) {
        main(() -> {
            EditText input = screen.findViewById(field);
            check(input.isShown() && input.length() == 0, "capture only an empty synthetic field");
            check((screen.getWindow().getAttributes().flags & WindowManager.LayoutParams.FLAG_SECURE) != 0,
                    "production entry protects private input");
            screen.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        });
    }

    private static ListView findChoices(View root) {
        if (root instanceof ListView choices) return choices;
        if (root instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                ListView match = findChoices(group.getChildAt(i));
                if (match != null) return match;
            }
        }
        return null;
    }

    private void openSetting(MainActivity screen, int label, boolean capture) throws Exception {
        main(() -> screen.findViewById(R.id.settings_button).performClick());
        if (capture) shot("window-settings");
        ListView[] list = {null};
        int[] index = {-1};
        main(() -> {
            for (View root : android.view.inspector.WindowInspector.getGlobalWindowViews()) {
                ListView choices = findChoices(root);
                if (choices != null && choices.isShown()) {
                    bounded(root, ContentDialogs.available(screen));
                    list[0] = choices;
                }
            }
            check(list[0] != null && list[0].getAdapter().hasStableIds(), "real Settings rows have stable IDs");
            java.util.Set<Long> commands = new java.util.HashSet<>();
            for (int i = 0; i < list[0].getCount(); i++) {
                long id = list[0].getItemIdAtPosition(i);
                check(commands.add(id), "unique command ID");
                if (id == label) index[0] = i;
            }
            check(commands.size() == 6 && index[0] >= 0, "six distinct settings commands");
            list[0].setSelection(index[0]);
        });
        main(() -> {
            View row = list[0].getChildAt(index[0] - list[0].getFirstVisiblePosition());
            check(row instanceof TextView text && screen.getString(label).contentEquals(text.getText()),
                    "correct row reachable after scrolling");
            check(list[0].performItemClick(row, index[0], label), "setting activated");
        });
    }

    private static final int[] HOME_IDS = {R.id.open_gate_button, R.id.full_cleaning_button, R.id.full_mop_button,
            R.id.where_am_i_button, R.id.navigation_slot_1, R.id.navigation_slot_2, R.id.navigation_slot_3, R.id.internet_speed_tile};

    private static Rect[] homeBounds(MainActivity screen, boolean radio) {
        Rect[] bounds = new Rect[HOME_IDS.length];
        for (int i = 0; i < HOME_IDS.length; i++) {
            ViewGroup tile = screen.findViewById(HOME_IDS[i]);
            check(tile.isFocusable() && tile.isClickable() && !android.text.TextUtils.isEmpty(tile.getContentDescription()),
                    "each command has one named focus target");
            if (radio) touch(tile, screen.getWindow().getDecorView());
            int[] xy = new int[2];
            tile.getLocationOnScreen(xy);
            bounds[i] = new Rect(xy[0], xy[1], xy[0] + tile.getWidth(), xy[1] + tile.getHeight());
            if (i < 4) {
                TextView title = (TextView) tile.getChildAt(1);
                check(title.length() > 0 && title.getText().toString().contentEquals(tile.getContentDescription()),
                        "action caption matches accessible command");
                check(title.getLineCount() == 1, "full label fits without splitting words");
            } else {
                ViewGroup copy = (ViewGroup) tile.getChildAt(1);
                for (int j = 0; j < 2; j++) {
                    TextView text = (TextView) copy.getChildAt(j);
                    check(text.length() > 0 && tile.getContentDescription().toString().contains(text.getText().toString().split(" · ")[0]),
                            "shortcut name and hint are visible and described");
                    check(text.getLayout().getHeight() <= text.getHeight(), "no shortcut line clipped");
                }
            }
        }
        if (radio) {
            check(bounds[0].right < bounds[1].left && bounds[0].top == bounds[1].top
                    && bounds[0].bottom < bounds[2].top && bounds[2].top == bounds[3].top
                    && bounds[2].left == bounds[0].left && bounds[3].left == bounds[1].left
                    && bounds[1].right < bounds[4].left && bounds[4].top == bounds[0].top
                    && bounds[7].bottom == bounds[3].bottom, "two by two actions beside four shortcuts");
            for (int i = 5; i < bounds.length; i++) {
                check(bounds[i - 1].bottom < bounds[i].top && bounds[i].left == bounds[4].left,
                        "ordered shortcuts form a single column");
            }
        } else {
            for (int i = 1; i < bounds.length; i++) {
                check(bounds[i - 1].bottom < bounds[i].top && bounds[i].left == bounds[0].left,
                        "short windows and large text use a single scrolling column");
            }
        }
        return bounds;
    }

    private void verifyConfirmation(MainActivity screen) {
        ViewGroup parent = screen.findViewById(android.R.id.content);
        View[] icon = {null};
        boolean[] enabled = {false};
        main(() -> {
            enabled[0] = android.animation.ValueAnimator.areAnimatorsEnabled();
            icon[0] = new View(screen);
            parent.addView(icon[0], 1, 1);
            long start = SystemClock.uptimeMillis();
            MaterialUi.confirm(icon[0]);
            check(SystemClock.uptimeMillis() - start < 250, "confirmation updates immediately");
            check(icon[0].getAlpha() == (enabled[0] ? .65f : 1f)
                    && icon[0].getScaleX() == (enabled[0] ? .94f : 1f)
                    && icon[0].getScaleY() == icon[0].getScaleX(),
                    "motion respects system preference on the first frame");
            MaterialUi.confirm(icon[0]); // Interrupt the first animation before it settles.
        });
        if (enabled[0]) {
            long deadline = SystemClock.uptimeMillis() + 5000;
            boolean[] complete = {false};
            do {
                SystemClock.sleep(50);
                main(() -> complete[0] = icon[0].getAlpha() == 1f && icon[0].getScaleX() == 1f);
            } while (!complete[0] && SystemClock.uptimeMillis() < deadline);
        }
        main(() -> {
            check(icon[0].getAlpha() == 1f && icon[0].getScaleX() == 1f && icon[0].getScaleY() == 1f,
                    "confirmation returns to its final state without a second event");
            parent.removeView(icon[0]);
        });
    }

    private void verifyMenu(MainActivity screen) {
        var config = screen.getResources().getConfiguration();
        boolean radio = config.screenWidthDp >= 1200 && config.screenHeightDp >= 700 && config.fontScale <= 1.01f;
        FrameLayout host = screen.findViewById(R.id.automation_progress_host);
        View[] banner = {null};
        Rect[][] before = {null};
        main(() -> {
            before[0] = homeBounds(screen, radio);
            banner[0] = AutomationBanner.create(screen);
            host.addView(banner[0], new FrameLayout.LayoutParams(-1, -2));
            AutomationBanner.render(banner[0], state(Kind.DEPARTURE, Phase.CANDIDATE, Reason.NONE));
        });
        main(() -> {
            check(!screen.findViewById(R.id.automation_status).isShown(), "one status at a time");
            Button cancel = host.findViewById(R.id.banner_cancel_attempt);
            check(cancel.isShown() && cancel.isEnabled() && cancel.hasOnClickListeners()
                    && cancel.getHeight() >= dp(screen, 76), "active banner has live 76dp cancellation");
            touch(cancel, host);
            if (radio) {
                check(java.util.Arrays.equals(before[0], homeBounds(screen, true)), "banner never moves commands");
                ((TextView) host.findViewById(R.id.banner_detail)).setText("Długi komunikat testowy. ".repeat(40));
            }
        });
        main(() -> {
            if (radio) {
                touch(host.findViewById(R.id.banner_cancel_attempt), host);
                check(host.findViewById(R.id.banner_body).canScrollVertically(1), "long detail scrolls within the status row");
                check(java.util.Arrays.equals(before[0], homeBounds(screen, true)), "long progress never moves commands");
            }
            AutomationBanner.render(banner[0], state(Kind.DEPARTURE, Phase.CANCELLING, Reason.NONE));
        });
        main(() -> {
            Button cancel = host.findViewById(R.id.banner_cancel_attempt);
            check(!cancel.isEnabled() && cancel.isShown(), "cleanup disables a second cancellation");
            if (radio) check(java.util.Arrays.equals(before[0], homeBounds(screen, true)), "cleanup never moves commands");
            host.removeView(banner[0]);
        });
        main(() -> {
            check(screen.findViewById(R.id.automation_status).isShown(), "idle status restored");
            if (radio) check(java.util.Arrays.equals(before[0], homeBounds(screen, true)), "idle restores exact bounds");
            ((MenuViewport) screen.findViewById(R.id.menu_content).getParent().getParent()).scrollTo(0, 0);
        });
    }

    private void closeInfo(String expected, int dismissId) {
        main(() -> {
            for (View root : android.view.inspector.WindowInspector.getGlobalWindowViews()) {
                TextView text = root.findViewById(android.R.id.message);
                if (text != null && text.isShown() && text.getText().toString().contains(expected)) {
                    Button dismiss = root.findViewById(dismissId);
                    touch(dismiss, root);
                    if (dismissId == android.R.id.button2) {
                        check(target.getString(R.string.close).contentEquals(dismiss.getText()),
                                "media dialog closes without opening system settings");
                    }
                    check(dismiss.performClick(), "dismiss information dialog");
                    return;
                }
            }
            throw new AssertionError("information dialog missing");
        });
    }

    private void openLongGroup(MainActivity screen, NavigationConfig.Slot group) {
        check(group != null && group.destinations().size() == 12, "fixture opens a chooser, never a direct route");
        ViewGroup shortcut = screen.findViewById(R.id.navigation_slot_2);
        main(() -> shortcut.requestRectangleOnScreen(new Rect(0, 0, shortcut.getWidth(), shortcut.getHeight()), true));
        main(() -> {
            touch(shortcut, screen.getWindow().getDecorView());
            ViewGroup copy = (ViewGroup) shortcut.getChildAt(1);
            TextView title = (TextView) copy.getChildAt(0);
            TextView hint = (TextView) copy.getChildAt(1);
            String expectedHint = target.getResources().getQuantityString(R.plurals.navigation_places, 12, 12);
            check(group.label().contentEquals(title.getText()) && expectedHint.contentEquals(hint.getText()),
                    "full group name and destination count on shortcut");
            for (TextView label : new TextView[]{title, hint}) {
                android.text.Layout layout = label.getLayout();
                check(label.isShown() && layout != null && layout.getLineCount() > 0
                        && layout.getHeight() <= label.getHeight() && label.getBottom() <= copy.getHeight()
                        && layout.getLineEnd(layout.getLineCount() - 1) == label.length(), "complete shortcut text fits");
                if (android.text.Layout.getDesiredWidth(label.getText(), label.getPaint()) > layout.getWidth() + 1) {
                    check(layout.getLineCount() > 1, "long shortcut text wraps");
                }
                for (int line = 0; line < layout.getLineCount(); line++) {
                    check(layout.getEllipsisCount(line) == 0 && layout.getLineMax(line) <= layout.getWidth() + 1,
                            "long shortcut has no ellipsis or clipped line");
                }
            }
            var node = shortcut.createAccessibilityNodeInfo();
            check((group.label() + ", " + expectedHint).contentEquals(node.getContentDescription())
                    && Button.class.getName().contentEquals(node.getClassName()), "full group name on accessible button");
            check(shortcut.performClick(), "open the group without choosing a destination");
        });
    }

    private void run() throws Exception {
        check(Build.VERSION.SDK_INT >= 33, "capture requires per-app locale support");
        check(target.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=android.content.pm.PackageManager.PERMISSION_GRANTED,"GPS permission must stay denied");
        var service = test.getUiAutomation().getServiceInfo();
        service.flags |= android.accessibilityservice.AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
                | android.accessibilityservice.AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS;
        test.getUiAutomation().setServiceInfo(service);
        check(!HomeMonitorService.ready(target),"monitor cannot start");
        check(!target.getSharedPreferences("gate_settings",0).contains("gate_number"),"fresh synthetic emulator data required");
        MainActivity screen=(MainActivity)test.startActivitySync(new Intent(target,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        // Only this empty synthetic form is capturable; production configuration stays protected.
        allowEmptyPreview(screen, R.id.gate_number_input);
        shot("window-first-run");
        main(() -> {
            screen.findViewById(R.id.save_number_button).performClick();
            screen.findViewById(R.id.save_number_button).performClick();
            check(screen.findViewById(R.id.gate_number_error).isShown(), "invalid input explained");
            check(new GateNumberStore(target).read() == null, "failed validation writes nothing");
        });
        shot("window-invalid");
        main(()->{
            ((EditText)screen.findViewById(R.id.gate_number_input)).setText("000000000");
            screen.findViewById(R.id.save_number_button).performClick();
            check(screen.findViewById(R.id.menu_content).isShown(), "save returns to menu");
        }); shot("window-menu");
        verifyConfirmation(screen);
        verifyMenu(screen);
        openSetting(screen, R.string.settings_gate, true);
        allowEmptyPreview(screen, R.id.gate_number_input);
        shot("window-number-setup");
        main(() -> {
            EditText input = screen.findViewById(R.id.gate_number_input);
            input.setText("000");
            screen.findViewById(R.id.cancel_number_button).performClick();
            check(screen.findViewById(R.id.menu_content).isShown() && input.length() == 0, "Cancel clears the draft");
            check("000000000".equals(new GateNumberStore(target).read()), "Cancel leaves saved number intact");
        });
        openSetting(screen, R.string.settings_robot, false);
        allowEmptyPreview(screen, R.id.roborock_input);
        shot("window-robot-setup");
        main(() -> screen.findViewById(R.id.cancel_roborock_button).performClick());
        // Renderer-only action/error states: no manualAction, executor, Binder or transport is called.
        main(()->{
            screen.findViewById(R.id.menu_content).setVisibility(View.GONE);
            screen.findViewById(R.id.call_status_content).setVisibility(View.VISIBLE);
            ((TextView)screen.findViewById(R.id.status_title)).setText("Nie udało się wykonać czynności");
            ((TextView)screen.findViewById(R.id.status_description)).setText("Przykładowy długi komunikat: sprawdź połączenie telefonu i konfigurację. Nie wysłano żadnego polecenia.");
            screen.findViewById(R.id.progress).setVisibility(View.GONE);
            screen.findViewById(R.id.error_actions).setVisibility(View.VISIBLE);
        }); shot("window-error");
        ScrollView actionScroll=(ScrollView)screen.findViewById(R.id.call_status_content).getParent().getParent();
        main(()->{
            boolean compactNormal=target.getResources().getConfiguration().screenHeightDp<600 && getFontScale()<=1.01f;
            if(compactNormal) {
                touch(screen.findViewById(R.id.retry_button),screen.getWindow().getDecorView());
                touch(screen.findViewById(R.id.close_button),screen.getWindow().getDecorView());
            }
            actionScroll.fullScroll(View.FOCUS_DOWN);
        });
        shot("window-error-bottom");
        main(()->{
            touch(screen.findViewById(R.id.retry_button),screen.getWindow().getDecorView());
            touch(screen.findViewById(R.id.close_button),screen.getWindow().getDecorView());
            actionScroll.fullScroll(View.FOCUS_UP);
        });
        main(()->invoke(screen,"showMenu"));
        AlertDialog[] alert={null};
        openSetting(screen, R.string.settings_location, false);
        shot("window-location");
        closeInfo("Brak konfiguracji GPS", android.R.id.button1);
        openSetting(screen, R.string.settings_maps, false);
        shot("window-attribution");
        closeInfo("OpenStreetMap", android.R.id.button1);
        openSetting(screen, R.string.yanosik_notification_access, false);
        shot("window-media-access");
        closeInfo(target.getString(R.string.yanosik_access_explanation), android.R.id.button2);
        main(()->alert[0]=ContentDialogs.show(screen,new AlertDialog.Builder(screen).setMessage("Wyzerować czas i dystans?")
                .setNegativeButton("Anuluj",null).setPositiveButton("Reset",null)));
        shot("window-trip-reset"); main(()->{touch(alert[0].getButton(AlertDialog.BUTTON_POSITIVE),alert[0].getWindow().getDecorView());alert[0].dismiss();});
        JSONObject fixture=new JSONObject(NavigationGroupChecks.fixture(12));
        JSONObject group=fixture.getJSONArray("slots").getJSONObject(0);
        group.put("label","Bardzo długa przykładowa grupa celów podróży");
        for(int n=0;n<12;n++)group.getJSONArray("destinations").getJSONObject(n)
                .put("label","Cel pokazowy "+(n+1)+": Hala Błękitnych Obłoków")
                .put("address","Przykładowa Aleja Srebrzystych Ogrodów 123, Miejscowość Testowa");
        NavigationConfig config = NavigationConfig.parse(fixture.toString());
        new NavigationStore(target).save(config);
        main(()->invoke(screen,"showMenu"));
        NavigationPanel navigation=(NavigationPanel)get(screen,"navigation");
        openLongGroup(screen, config.slot(1));
        Dialog chooser=(Dialog)get(navigation,"selector");
        check(chooser!=null,"real destination chooser visible"); shot("window-navigation-long");
        main(()->{
            View root=chooser.getWindow().getDecorView(); bounded(root,ContentDialogs.available(screen));
            View close=findDescription(root,target.getString(R.string.navigation_close));touch(close,root);
            ScrollView scroll=findScroll(root);check(scroll!=null&&scroll.canScrollVertically(1),"12 long destinations remain scrollable");
            scroll.fullScroll(View.FOCUS_DOWN);
        }); shot("window-navigation-last"); main(navigation::destroy);
        FrameLayout host=screen.findViewById(R.id.automation_progress_host);
        View[] banner={null};
        main(()->{
            banner[0]=AutomationBanner.create(screen);host.removeAllViews();
            host.addView(banner[0],new FrameLayout.LayoutParams(-1,-2));
            AutomationBanner.render(banner[0],state(Kind.YANOSIK,Phase.CANDIDATE,Reason.NONE));
        }); shot("window-inline-detection"); main(()->inspectBanner(banner[0],false,"inline-detection"));
        SpeedTestView[] speed = {null};
        main(() -> {
            Runnable forbidden = () -> { throw new AssertionError("renderer only"); };
            speed[0] = new SpeedTestView(screen, forbidden, forbidden, forbidden);
            screen.setContentView(speed[0]);
            speed[0].connection(new SpeedConnection(null, SpeedConnection.Transport.NONE, false));
            speed[0].error(R.string.speed_no_access, R.string.speed_no_network_copy, false);
        });
        shot("window-speed-offline");
        main(() -> {
            speed[0].connection(new SpeedConnection(null, SpeedConnection.Transport.WIFI, true));
            speed[0].running();
            speed[0].stage(2);
            speed[0].metrics(null, null, 12.0);
        });
        shot("window-speed-running");
        main(() -> {
            speed[0].metrics(42500000.0, 11500000.0, 12.0);
            speed[0].result();
        });
        shot("window-speed-result");
        main(screen::finish);
        SystemClock.sleep(200);
        Context display=target.createDisplayContext(target.getSystemService(DisplayManager.class).getDisplay(Display.DEFAULT_DISPLAY));
        Context window=Build.VERSION.SDK_INT>=30?display.createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,null):display;
        Context themed=new ContextThemeWrapper(window,R.style.Theme_DuduGate);
        WindowManager windows=window.getSystemService(WindowManager.class);
        FloatingPanelPosition[] position={null};
        String[] names={"detection","yanosik-start","spotify-start","spotify-wait","media-error","media-success","cancelling"};
        Kind[] kinds={Kind.YANOSIK,Kind.YANOSIK,Kind.SPOTIFY,Kind.SPOTIFY,Kind.SPOTIFY,Kind.SPOTIFY,Kind.SPOTIFY};
        Phase[] phases={Phase.CANDIDATE,Phase.STARTED,Phase.STARTED,Phase.WAITING,Phase.SKIPPED,Phase.SUCCEEDED,Phase.CANCELLING};
        Reason[] reasons={Reason.NONE,Reason.NONE,Reason.NONE,Reason.PRIORITY,Reason.MEDIA_NO_ACCESS,Reason.NONE,Reason.NONE};
        try {
            main(()->{
                banner[0]=AutomationBanner.createFloating(themed);
                position[0]=new FloatingPanelPosition(themed,windows,new TripOverlayPreferences(target,"window_fixture_progress",.5f),560,()->{throw new AssertionError("overlay attach failed");});
                AutomationBanner.render(banner[0],state(kinds[0],phases[0],reasons[0]));
                position[0].attach((PanelDragLayout)banner[0],"Synthetic progress preview",.8f);
            });
            for(int n=0;n<names.length;n++) {
                final int at=n;
                main(()->{AutomationBanner.render(banner[0],state(kinds[at],phases[at],reasons[at]));position[0].refresh();});
                shot("window-floating-"+names[n]);
                main(()->{inspectBanner(banner[0],true,names[at]);record(names[at],banner[0]);});
            }
            // Deliberately exhaust height: full message scrolls while cancel remains reachable.
            main(()->{
                AutomationBanner.render(banner[0],state(Kind.SPOTIFY,Phase.STARTED,Reason.NONE));
                ((TextView)banner[0].findViewById(R.id.banner_detail)).setText(("Bardzo długi przykładowy komunikat po polsku. ").repeat(35));
                position[0].refresh();
            }); shot("window-floating-long-scroll");
            main(()->{inspectBanner(banner[0],true,"long-scroll");check(((ScrollView)banner[0].findViewById(R.id.banner_body)).canScrollVertically(1),"long text scrolls instead of hiding cancellation");});
        } finally {main(()->{if(position[0]!=null)position[0].remove();});}
        int[] opened={0},hidden={0};
        main(()->{
            TripLocationCard card=new TripLocationCard(themed,v->opened[0]++,v->hidden[0]++,null);banner[0]=card;
            card.render("Miejscowość Testowa","Przykładowa Aleja Bardzo Długich Błękitnych Obłoków Testowych przy Srebrzystych Ogrodach");
            position[0]=new FloatingPanelPosition(themed,windows,new TripOverlayPreferences(target,"window_fixture_street",1),286,()->{throw new AssertionError("street attach failed");});
            position[0].attach(card,"Synthetic street preview",1f);
        }); shot("window-street-preserved");
        main(()->{
            touch(banner[0].findViewById(R.id.trip_overlay_close),banner[0]);
            banner[0].findViewById(R.id.trip_overlay_close).performClick();
            check(hidden[0]==1&&opened[0]==0,"X only hides; it never opens/cancels an action");
            position[0].remove();
            check(!HomeActions.busy(),"preview never owns an action executor");
            check(!target.getSharedPreferences("gate_settings",0).contains("last_dial_started_at"),"preview never reserves/sends a call");
        });
        JSONObject result=new JSONObject().put("trees",trees).put("files",files).put("measurements",dimensions).put("synthetic",true)
                .put("font_scale",target.getResources().getConfiguration().fontScale)
                .put("width_px",target.getResources().getDisplayMetrics().widthPixels)
                .put("height_px",target.getResources().getDisplayMetrics().heightPixels)
                .put("density",target.getResources().getDisplayMetrics().densityDpi);
        try(var output=new FileOutputStream(new File(target.getExternalFilesDir(null),"window-layout-files.json"))) {
            output.write(result.toString(2).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }
    }
    private static ProgressModel.State state(Kind kind,Phase phase,Reason reason) {
        return new ProgressModel.State(7001,1,kind,phase,.65,reason,Long.MAX_VALUE,Long.MAX_VALUE,7001);
    }
    private void inspectBanner(View root,boolean floating,String scenario) {
        check(root.getWidth()>0&&root.getHeight()>0,"banner measured");
        Button cancel=root.findViewById(R.id.banner_cancel_attempt);
        if(cancel.getVisibility()==View.VISIBLE)touch(cancel,root);
        for(int id:new int[]{R.id.banner_title,R.id.banner_detail}) {
            TextView text=root.findViewById(id); android.text.Layout layout=text.getLayout();
            check(layout!=null&&layout.getLineCount()>0,"message has measured lines");
            check(layout.getLineEnd(layout.getLineCount()-1)==text.length(),"full text retained in scroll content");
            for(int line=0;line<layout.getLineCount();line++) {
                check(layout.getEllipsisCount(line)==0,"message is never ellipsized");
                check(layout.getLineMax(line)<=layout.getWidth()+1,
                        scenario+" "+text.getResources().getResourceEntryName(id)+" line="+line
                        +" visibleWidth="+layout.getLineMax(line)+" withWhitespace="+layout.getLineWidth(line)
                        +" column="+layout.getWidth()+" font="+getFontScale()+" text="+text.getText());
            }
        }
        if(floating) {
            WindowManager.LayoutParams p=(WindowManager.LayoutParams)root.getLayoutParams();
            check(p.height==root.getHeight(),"native window matches measured content height");
            check((p.flags&WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)!=0,"overlay does not steal focus");
            check((p.flags&WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL)!=0,"outside touches pass through");
            check(root.getWidth()<=dp(root.getContext(),560),"progress width stays bounded");
        }
    }
    private void record(String name,View root) {
        try { dimensions.put(new JSONObject().put("scenario",name).put("width",root.getWidth()).put("height",root.getHeight())
                .put("title_lines",((TextView)root.findViewById(R.id.banner_title)).getLineCount())
                .put("detail_lines",((TextView)root.findViewById(R.id.banner_detail)).getLineCount())
                .put("stacked",((LinearLayout)root).getOrientation()==LinearLayout.VERTICAL)); }
        catch(JSONException error){throw new AssertionError(error);}
    }
    private static void bounded(View root,Rect available) {
        check(root.getWidth()<=available.width()&&root.getHeight()<=available.height(),"dialog stays within available window");
    }
    private static void touch(View button,View root) {
        check(button!=null,"control exists");int minimum=dp(root.getContext(),48);
        check(button.getWidth()>=minimum&&button.getHeight()>=minimum,"control has at least48dp touch target");
        Rect visible=new Rect();check(button.getGlobalVisibleRect(visible)&&visible.width()==button.getWidth()&&visible.height()==button.getHeight(),"entire control visible");
    }
    private static View findDescription(View view,String description) {
        if(description.contentEquals(view.getContentDescription()==null?"":view.getContentDescription()))return view;
        if(view instanceof ViewGroup group)for(int n=0;n<group.getChildCount();n++){View found=findDescription(group.getChildAt(n),description);if(found!=null)return found;}return null;
    }
    private static ScrollView findScroll(View view) {
        if(view instanceof ScrollView scroll && scroll.getChildAt(0) instanceof LinearLayout list && list.getChildCount()==12)return scroll;
        if(view instanceof ViewGroup group)for(int n=0;n<group.getChildCount();n++){ScrollView found=findScroll(group.getChildAt(n));if(found!=null)return found;}return null;
    }
    private float getFontScale(){return target.getResources().getConfiguration().fontScale;}
    private static int dp(Context context,int value){return Math.round(value*context.getResources().getDisplayMetrics().density);}
    private static Object get(Object object,String name){try{var field=object.getClass().getDeclaredField(name);field.setAccessible(true);return field.get(object);}catch(Exception error){throw new AssertionError(error);}}
    private static void field(Object object,String name,Object value){try{var field=object.getClass().getDeclaredField(name);field.setAccessible(true);field.set(object,value);}catch(Exception error){throw new AssertionError(error);}}
    private static void invoke(Object object,String method){invoke(object,method,new Class<?>[]{});}
    private static void invoke(Object object,String method,Class<?>[] types,Object...args){try{var call=object.getClass().getDeclaredMethod(method,types);call.setAccessible(true);call.invoke(object,args);}catch(Exception error){throw new AssertionError(error);}}
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
}
