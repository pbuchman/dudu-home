package com.pbuchman.duduhome.ui;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.view.Window;
import android.view.WindowManager;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import com.pbuchman.duduhome.R;
import com.pbuchman.duduhome.automation.HomeActions;
import com.pbuchman.duduhome.navigation.*;
import com.pbuchman.duduhome.speed.SpeedConnection;
import java.io.InputStream;

/** Owns the manual destination and internet test shortcuts. */
final class NavigationPanel {
    private static final int PICK_DOCUMENT = 201;
    private static final int[] SLOT_IDS = {R.id.navigation_slot_1, R.id.navigation_slot_2, R.id.navigation_slot_3};
    private static final int[] SLOT_BACKGROUNDS = {R.drawable.tile_gate, R.drawable.tile_cleaning, R.drawable.tile_mop};
    private final Activity activity;
    private final MapsLauncher maps;
    private final android.content.res.Resources polishResources;
    private final java.util.function.BooleanSupplier allowed;
    private final ConnectivityManager connectivity;
    private final Handler main;
    private final java.util.concurrent.Executor documents;
    private final java.util.function.IntConsumer importFeedback;
    private ConnectivityManager.NetworkCallback networkCallback;
    private boolean picking, reading, launching, interruptedImport, destroyed;
    private boolean stateSaved;
    private long importGeneration;
    private Runnable deferredImport;
    private Dialog selector;
    private int selectedSlot = -1, restoreSlot = -1;
    NavigationPanel(Activity activity, java.util.function.BooleanSupplier allowed, Bundle saved) {
        this(activity, allowed, saved, new MapsLauncher(activity));
    }
    NavigationPanel(Activity activity, java.util.function.BooleanSupplier allowed, Bundle saved, MapsLauncher maps) {
        this(activity, allowed, saved, maps,
                task -> new Thread(task, "navigation-document").start(),
                text -> Toast.makeText(activity, text, Toast.LENGTH_LONG).show());
    }
    NavigationPanel(Activity activity, java.util.function.BooleanSupplier allowed, Bundle saved, MapsLauncher maps,
            java.util.concurrent.Executor documents, java.util.function.IntConsumer importFeedback) {
        this.activity = activity; this.allowed = allowed; this.maps = maps;
        this.documents = documents; this.importFeedback = importFeedback;
        connectivity = activity.getSystemService(ConnectivityManager.class);
        main = new Handler(activity.getMainLooper());
        // The current UI copy is Polish even when the head unit uses another system language.
        android.content.res.Configuration language = new android.content.res.Configuration(activity.getResources().getConfiguration());
        language.setLocale(java.util.Locale.forLanguageTag("pl"));
        polishResources = activity.createConfigurationContext(language).getResources();
        picking = saved != null && saved.getBoolean("navigation_picker");
        interruptedImport = saved != null && saved.getBoolean("navigation_import_interrupted");
        restoreSlot = saved == null ? -1 : saved.getInt("navigation_selector", -1);
    }
    boolean busy() { return picking || reading || selector != null; }
    void saveState(Bundle state) {
        // The restored snapshot cannot observe a later commit from this instance.
        stateSaved = true;
        state.putBoolean("navigation_picker", picking);
        state.putInt("navigation_selector", selectedSlot);
        state.putBoolean("navigation_import_interrupted", reading || interruptedImport);
    }
    void destroy() {
        destroyed = true;
        deferredImport = null;
        paused();
        if (selector != null) selector.dismiss();
    }
    void resumed() {
        launching = false;
        stateSaved = false;
        Runnable pending = deferredImport;
        deferredImport = null;
        if (pending != null) pending.run();
        if (interruptedImport) {
            interruptedImport = false;
            importFeedback.accept(R.string.navigation_import_interrupted);
        }
        if (connectivity != null && networkCallback == null) {
            ConnectivityManager.NetworkCallback callback = new ConnectivityManager.NetworkCallback() {
                @Override public void onAvailable(Network network) { changed(); }
                @Override public void onCapabilitiesChanged(Network network, NetworkCapabilities capabilities) { changed(); }
                @Override public void onLost(Network network) { changed(); }

                private void changed() {
                    main.post(() -> {
                        if (networkCallback == this) refreshSpeedTile();
                    });
                }
            };
            try {
                connectivity.registerDefaultNetworkCallback(callback);
                networkCallback = callback;
            } catch (RuntimeException ignored) {
                // The menu still reads a current snapshot when resumed or rendered.
            }
        }
        refreshSpeedTile();
    }
    void paused() {
        if (networkCallback != null) {
            connectivity.unregisterNetworkCallback(networkCallback);
            networkCallback = null;
        }
    }

    void render() {
        render(activity.getResources().getConfiguration().screenWidthDp);
    }

    void render(int screenWidthDp) {
        NavigationConfig config;
        try { config = new NavigationStore(activity).load(); }
        catch (Exception ignored) { config = NavigationConfig.empty(); toast(R.string.navigation_invalid); }
        LinearLayout row = activity.findViewById(R.id.navigation_tiles);
        View focused = row.findFocus();
        int focusedId = focused == null ? View.NO_ID : focused.getId();
        row.removeAllViews();
        boolean narrow = screenWidthDp < 600;
        row.setOrientation(narrow ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        // The root menu has 32dp on either side, with three 16dp gaps in the wide row.
        int tileWidth = narrow ? screenWidthDp - 64 : (screenWidthDp - 64 - 48) / 4;
        boolean compact = tileWidth < 220;
        boolean showArrow = tileWidth >= 155;
        for (int slot = 0; slot < NavigationConfig.SLOT_COUNT; slot++) {
            NavigationConfig.Slot group = config.slot(slot);
            boolean empty = group == null;
            boolean multiple = !empty && group.destinations().size() > 1;
            final int slotIndex = slot;
            int image = empty ? R.drawable.ic_navigation_empty : switch (group.icon()) {
                case "home" -> R.drawable.art_navigation_home;
                case "squash" -> R.drawable.art_navigation_squash;
                default -> R.drawable.art_navigation_pin;
            };
            String title = empty ? activity.getString(R.string.navigation_slot, slot + 1) : group.label();
            String hint = empty ? activity.getString(R.string.navigation_empty)
                    : multiple ? polishResources.getQuantityString(R.plurals.navigation_places,
                            group.destinations().size(), group.destinations().size())
                    : activity.getString(R.string.navigation_go);
            int arrow = empty || !showArrow ? 0 : multiple ? R.drawable.ic_navigation_chevron : R.drawable.ic_navigation_arrow;
            int background = empty ? R.drawable.navigation_empty : SLOT_BACKGROUNDS[slot];
            int color = empty ? R.color.text_secondary : R.color.tile_ink;
            LinearLayout tile = addTile(row, SLOT_IDS[slot], background, narrow, compact);
            addTileContent(tile, image, arrow, title, hint, color, compact);
            tile.setContentDescription(title + ", " + hint);
            tile.setOnClickListener(v -> {
                if (busy() || launching || !allowed.getAsBoolean()) return;
                if (empty) {
                    ContentDialogs.show(activity, new AlertDialog.Builder(activity).setTitle(R.string.navigation_empty)
                            .setMessage(R.string.navigation_empty_help).setPositiveButton("OK", null));
                    return;
                }
                if (multiple) showSelector(slotIndex, group);
                else launch(group.destinations().get(0));
            });
        }
        LinearLayout speed = addTile(row, R.id.internet_speed_tile, R.drawable.tile_mop, narrow, compact);
        TextView status = addTileContent(speed, R.drawable.ic_speed_tile_gauge,
                showArrow ? R.drawable.ic_navigation_chevron : 0,
                activity.getString(R.string.speed_title), "", R.color.tile_ink, compact);
        status.setId(R.id.internet_speed_status);
        speed.setOnClickListener(v -> openSpeedTest());
        refreshSpeedTile();
        if (focusedId != View.NO_ID) {
            View replacement = row.findViewById(focusedId);
            if (replacement != null) replacement.requestFocus();
        }
        int restore = restoreSlot;
        restoreSlot = -1;
        if (restore >= 0 && restore < NavigationConfig.SLOT_COUNT && !busy() && allowed.getAsBoolean()) {
            NavigationConfig.Slot group = config.slot(restore);
            if (group != null && group.destinations().size() > 1) showSelector(restore, group);
        }
    }

    private LinearLayout addTile(LinearLayout row, int id, int background, boolean narrow, boolean compact) {
        LinearLayout tile = new LinearLayout(activity);
        tile.setId(id);
        tile.setGravity(Gravity.CENTER_VERTICAL);
        int padding = compact ? 10 : 16;
        tile.setPadding(dp(padding), dp(12), dp(padding), dp(12));
        tile.setMinimumHeight(dp(compact ? 108 : 132));
        tile.setBackgroundResource(background);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(
                narrow ? LinearLayout.LayoutParams.MATCH_PARENT : 0,
                narrow ? LinearLayout.LayoutParams.WRAP_CONTENT : LinearLayout.LayoutParams.MATCH_PARENT,
                narrow ? 0 : 1);
        if (row.getChildCount() > 0) {
            if (narrow) size.topMargin = dp(12);
            else size.setMarginStart(dp(16));
        }
        row.addView(tile, size);
        tile.setClickable(true);
        tile.setFocusable(true);
        tile.setDescendantFocusability(android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        tile.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View host, android.view.accessibility.AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName(Button.class.getName());
            }
        });
        return tile;
    }

    private TextView addTileContent(LinearLayout tile, int image, int arrow, String title, String hint,
                                    int color, boolean compact) {
        ImageView icon = new ImageView(activity);
        icon.setImageResource(image);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        int iconWidth = compact ? (arrow == 0 ? 28 : 38) : 64;
        tile.addView(icon, new LinearLayout.LayoutParams(dp(iconWidth), dp(compact ? 44 : 80)));

        LinearLayout copy = new LinearLayout(activity);
        copy.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams copySize = new LinearLayout.LayoutParams(0, -2, 1);
        copySize.setMarginStart(dp(compact ? 6 : 10));
        tile.addView(copy, copySize);
        TextView label = words(title, compact ? 18 : 22, color);
        label.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        if (tile.getId() != R.id.internet_speed_tile) {
            label.setMaxLines(2);
            label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        }
        label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        copy.addView(label);
        TextView subtitle = words(hint, compact ? 14 : 16, color);
        subtitle.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams subtitleSize = new LinearLayout.LayoutParams(-1, -2);
        subtitleSize.topMargin = dp(compact ? 3 : 6);
        copy.addView(subtitle, subtitleSize);
        if (arrow != 0) {
            ImageView indicator = new ImageView(activity);
            indicator.setImageResource(arrow);
            indicator.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            int width = dp(compact ? 18 : 24);
            LinearLayout.LayoutParams arrowSize = new LinearLayout.LayoutParams(width, width);
            arrowSize.setMarginStart(dp(compact ? 4 : 6));
            tile.addView(indicator, arrowSize);
        }
        return subtitle;
    }

    private void refreshSpeedTile() {
        View tile = activity.findViewById(R.id.internet_speed_tile);
        if (tile == null) return;
        SpeedConnection connection = SpeedConnection.current(activity);
        String network = activity.getString(connection.network() == null ? R.string.speed_tile_no_network : connection.label());
        String budget = activity.getString(R.string.speed_tile_budget);
        String status = activity.getString(R.string.speed_tile_status, network, budget);
        TextView subtitle = tile.findViewById(R.id.internet_speed_status);
        if (status.contentEquals(subtitle.getText())) return;
        subtitle.setText(status);
        tile.setContentDescription(activity.getString(R.string.speed_tile_description,
                activity.getString(R.string.speed_title), network, budget));
    }

    private void openSpeedTest() {
        if (busy() || launching || !allowed.getAsBoolean() || !HomeActions.allowsExternalLaunch()) return;
        launching = true;
        try {
            activity.startActivity(new Intent(activity, SpeedTestActivity.class));
        } catch (RuntimeException ignored) {
            launching = false;
            toast(R.string.speed_tile_unavailable);
        }
    }
    private boolean launch(NavigationConfig.Destination destination) {
        if (launching || !allowed.getAsBoolean()) return false;
        MapsLauncher.Result result = maps.launch(destination);
        switch (result) {
            case REQUESTED -> launching = true;
            case MISSING -> toast(R.string.navigation_maps_missing);
            case STORAGE_FAILED -> toast(R.string.navigation_storage_failed);
            case FAILED -> toast(R.string.navigation_launch_failed);
        }
        return result == MapsLauncher.Result.REQUESTED;
    }
    private void showSelector(int slot, NavigationConfig.Slot group) {
        if (busy() || launching || !allowed.getAsBoolean()) return;
        Dialog dialog = new Dialog(activity) {
            @Override public void dismiss() {
                super.dismiss();
                // Clear synchronously: a queued old dismiss callback must not clear a new selector.
                if (selector == this) selectionDismissed(slot);
            }
        };
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        int width = ContentDialogs.width(activity, 840);
        boolean compact = width < dp(600), narrow = width < dp(420);
        int padding = compact ? 16 : 24;
        LinearLayout content = new SelectorLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(padding), dp(18), dp(padding), dp(18));
        content.setBackground(shape(0xff1a303b, 28));
        LinearLayout header = new LinearLayout(activity);
        header.setGravity(Gravity.CENTER_VERTICAL);
        ImageView art = new ImageView(activity);
        art.setImageResource(switch (group.icon()) {
            case "home" -> R.drawable.art_navigation_home;
            case "squash" -> R.drawable.art_navigation_squash;
            default -> R.drawable.art_navigation_pin;
        });
        art.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        if (!narrow) header.addView(art, new LinearLayout.LayoutParams(dp(48), dp(48)));
        LinearLayout heading = new LinearLayout(activity); heading.setOrientation(LinearLayout.VERTICAL);
        TextView title = words(group.label(), compact ? 26 : 28, R.color.text_primary);
        if (android.os.Build.VERSION.SDK_INT >= 28) title.setAccessibilityHeading(true);
        heading.addView(title);
        heading.addView(words(activity.getString(R.string.navigation_choose), 18, R.color.text_secondary));
        ScrollView headingScroll = new ScrollView(activity); headingScroll.setFillViewport(false);
        headingScroll.addView(heading);
        LinearLayout.LayoutParams headingSize = new LinearLayout.LayoutParams(0, -2, 1);
        headingSize.setMarginStart(narrow ? 0 : dp(12)); headingSize.setMarginEnd(dp(8)); header.addView(headingScroll, headingSize);
        ImageButton close = new ImageButton(activity);
        close.setImageResource(R.drawable.ic_navigation_close);
        close.setContentDescription(activity.getString(R.string.navigation_close));
        close.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44ffffff), shape(0xff263f4b, 16), null));
        close.setOnClickListener(v -> dialog.dismiss());
        header.addView(close, new LinearLayout.LayoutParams(dp(48), dp(48)));
        content.addView(header);
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(false);
        LinearLayout list = new LinearLayout(activity); list.setOrientation(LinearLayout.VERTICAL);
        for (NavigationConfig.Destination d : group.destinations()) {
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(14), dp(12), dp(14), dp(12)); row.setMinimumHeight(dp(88));
            row.setBackgroundResource(R.drawable.tile_cleaning);
            ImageView pin = new ImageView(activity); pin.setImageResource(R.drawable.art_navigation_pin);
            pin.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            if (!narrow) row.addView(pin, new LinearLayout.LayoutParams(dp(44), dp(48)));
            LinearLayout labels = new LinearLayout(activity); labels.setOrientation(LinearLayout.VERTICAL);
            labels.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            labels.addView(words(d.label(), 22, R.color.tile_ink));
            if (!d.address().isEmpty()) {
                TextView address = words(d.address(), 16, R.color.tile_ink);
                address.setPadding(0, dp(5), 0, 0); labels.addView(address);
            }
            LinearLayout.LayoutParams labelsSize = new LinearLayout.LayoutParams(0, -2, 1);
            labelsSize.setMarginStart(narrow ? 0 : dp(12)); row.addView(labels, labelsSize);
            TextView go = words(activity.getString(R.string.navigation_drive), 20, R.color.tile_ink);
            go.setPadding(dp(12), 0, dp(10), 0);
            go.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO); if (!compact) row.addView(go);
            ImageView arrow = new ImageView(activity); arrow.setImageResource(R.drawable.ic_navigation_arrow);
            arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            row.addView(arrow, new LinearLayout.LayoutParams(dp(24), dp(24)));
            row.setContentDescription(d.label() + (d.address().isEmpty() ? "" : ", " + d.address())
                    + ", " + activity.getString(R.string.navigation_go));
            row.setClickable(true); row.setFocusable(true);
            row.setDescendantFocusability(android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS);
            row.setAccessibilityDelegate(new View.AccessibilityDelegate() {
                @Override public void onInitializeAccessibilityNodeInfo(View host, android.view.accessibility.AccessibilityNodeInfo info) {
                    super.onInitializeAccessibilityNodeInfo(host, info); info.setClassName(Button.class.getName());
                }
            });
            row.setOnClickListener(v -> {
                if (!allowed.getAsBoolean()) { dialog.dismiss(); return; }
                if (launch(d)) dialog.dismiss();
            });
            LinearLayout.LayoutParams rowSize = new LinearLayout.LayoutParams(-1, -2);
            if (list.getChildCount() > 0) rowSize.topMargin = dp(10);
            list.addView(row, rowSize);
        }
        scroll.addView(list);
        TextView footer = words(activity.getString(R.string.navigation_choice_help), 16, R.color.text_secondary);
        LinearLayout.LayoutParams scrollSize = new LinearLayout.LayoutParams(-1, -2);
        scrollSize.topMargin = dp(16); content.addView(scroll, scrollSize);
        LinearLayout.LayoutParams footerSize = new LinearLayout.LayoutParams(-1, -2); footerSize.topMargin = dp(12);
        content.addView(footer, footerSize);
        dialog.setContentView(content); dialog.setCanceledOnTouchOutside(true);
        selector = dialog; selectedSlot = slot;
        View menu = activity.findViewById(R.id.menu_content);
        menu.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams attributes = window.getAttributes(); attributes.dimAmount = .72f;
            window.setAttributes(attributes);
        }
        HomeActions.schedulingChanged();
    }
    /** Re-measure wrapped labels whenever the native window's available size changes. */
    private final class SelectorLayout extends LinearLayout {
        SelectorLayout(Activity owner) { super(owner); }
        @Override protected void onMeasure(int widthSpec, int heightSpec) {
            int width = MeasureSpec.getSize(widthSpec) - getPaddingLeft() - getPaddingRight();
            int limit = Math.max(1, ContentDialogs.available(activity).height() - dp(32));
            if (MeasureSpec.getMode(heightSpec) != MeasureSpec.UNSPECIFIED) limit = Math.min(limit, MeasureSpec.getSize(heightSpec));
            View header = getChildAt(0), scroll = getChildAt(1), footer = getChildAt(2);
            int exact = MeasureSpec.makeMeasureSpec(Math.max(1, width), MeasureSpec.EXACTLY);
            int natural = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
            // Very long group names scroll beside the persistent close control rather than truncating.
            header.measure(exact, MeasureSpec.makeMeasureSpec(Math.max(dp(48), limit / 3), MeasureSpec.AT_MOST));
            header.getLayoutParams().height = header.getMeasuredHeight();
            footer.measure(exact, natural);
            int remaining = Math.max(1, limit - getPaddingTop() - getPaddingBottom()
                    - header.getMeasuredHeight() - footer.getMeasuredHeight() - dp(28));
            scroll.getLayoutParams().height = LayoutParams.WRAP_CONTENT;
            scroll.measure(exact, MeasureSpec.makeMeasureSpec(remaining, MeasureSpec.AT_MOST));
            scroll.getLayoutParams().height = scroll.getMeasuredHeight();
            super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(limit, MeasureSpec.AT_MOST));
        }
    }
    private void selectionDismissed(int slot) {
        selector = null; selectedSlot = -1;
        activity.findViewById(R.id.menu_content).setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        if (!activity.isDestroyed() && !activity.isFinishing()) {
            View tile = activity.findViewById(SLOT_IDS[slot]);
            if (tile != null) tile.requestFocus();
        }
        HomeActions.schedulingChanged();
    }
    private GradientDrawable shape(int color, int radius) {
        GradientDrawable result = new GradientDrawable(); result.setColor(color); result.setCornerRadius(dp(radius)); return result;
    }
    private TextView words(String value, int size, int color) {
        TextView view = new TextView(activity); view.setText(value); view.setTextSize(size);
        view.setTextColor(activity.getColor(color)); return view;
    }
    void pick() {
        if (busy() || !allowed.getAsBoolean()) return;
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("*/*").putExtra(Intent.EXTRA_MIME_TYPES,
                        new String[]{"application/json", "text/json", "text/plain", "application/octet-stream"});
        picking = true; HomeActions.schedulingChanged();
        try { activity.startActivityForResult(intent, PICK_DOCUMENT); }
        catch (RuntimeException ignored) { picking = false; toast(R.string.navigation_picker_missing); }
    }
    boolean result(int request, int result, Intent data) {
        if (request != PICK_DOCUMENT) return false;
        if (destroyed) return true;
        picking = false;
        if (result != Activity.RESULT_OK || data == null || data.getData() == null) {
            HomeActions.schedulingChanged(); return true;
        }
        if (!allowed.getAsBoolean()) { HomeActions.schedulingChanged(); return true; }
        long generation = ++importGeneration;
        deferredImport = null;
        reading = true; importFeedback.accept(R.string.navigation_loading); HomeActions.schedulingChanged();
        android.net.Uri uri = data.getData();
        // Read on a worker. No persistent URI grant, permission to broad storage, or URI logging.
        documents.execute(() -> {
            NavigationConfig parsed = null;
            try (InputStream input = activity.getContentResolver().openInputStream(uri)) {
                parsed = NavigationStore.readDocument(input);
            } catch (Exception ignored) { /* Only the fixed user-facing error is exposed. */ }
            NavigationConfig document = parsed;
            activity.runOnUiThread(() -> finishImport(generation, document));
        });
        return true;
    }
    private void finishImport(long generation, NavigationConfig document) {
        if (generation != importGeneration || destroyed || activity.isDestroyed() || activity.isFinishing()) return;
        if (stateSaved) {
            // Retain only the parsed result, never its URI. Destroy discards it; resume may commit it.
            deferredImport = () -> finishImport(generation, document);
            return;
        }
        reading = false;
        try {
            if (document == null || !allowed.getAsBoolean()) throw new java.io.IOException();
            new NavigationStore(activity).save(document);
            render(); importFeedback.accept(R.string.navigation_imported);
        } catch (Exception ignored) { importFeedback.accept(R.string.navigation_import_failed); }
        HomeActions.schedulingChanged();
    }
    private int dp(int value) { return Math.round(value * activity.getResources().getDisplayMetrics().density); }
    private void toast(int text) { Toast.makeText(activity, text, Toast.LENGTH_LONG).show(); }
}
