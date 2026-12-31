package com.pbuchman.duduhome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.TextAppearanceSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.pbuchman.duduhome.R;
import com.pbuchman.duduhome.speed.SpeedConnection;
import com.pbuchman.duduhome.ui.MaterialUi.Command;
import java.text.NumberFormat;
import java.util.Locale;

// Constructed programmatically with its button callbacks.
@SuppressLint("ViewConstructor")
final class SpeedTestView extends FrameLayout {
    private static final int MATCH = LayoutParams.MATCH_PARENT;
    private static final int WRAP = LayoutParams.WRAP_CONTENT;
    private static final int NONE = 0;

    private final NumberFormat speedFormat = NumberFormat.getNumberInstance(Locale.forLanguageTag("pl"));
    private final NumberFormat pingFormat = NumberFormat.getIntegerInstance(Locale.forLanguageTag("pl"));
    private final boolean narrow;
    private final boolean stacked;
    private final boolean compact;
    private final View[] segments = new View[4];
    private final Metric download;
    private final Metric upload;
    private final Metric ping;
    private final TextView stage;
    private final TextView network;
    private final ImageView networkIcon;
    private final TextView errorTitle;
    private final TextView errorCopy;
    private final ImageView errorIcon;
    private final LinearLayout readings;
    private final LinearLayout error;
    private final Button cancel;
    private final Button retry;
    private final Button back;

    SpeedTestView(Context context, Runnable onCancel, Runnable onRetry, Runnable onBack) {
        super(context);
        var config = getResources().getConfiguration();
        int width = config.screenWidthDp;
        // The dashboard is capped at 820dp. A wide radio with enlarged text can
        // still need the same vertical metric layout as a split window.
        float readingWidth = Math.min(width, 880) / Math.max(1f, config.fontScale);
        compact = readingWidth < 660 || config.screenHeightDp < 600;
        narrow = readingWidth < 430;
        stacked = readingWidth < 300;
        int inset = space(compact ? R.dimen.space_panel : R.dimen.space_section);
        speedFormat.setMinimumFractionDigits(1);
        speedFormat.setMaximumFractionDigits(1);
        setBackgroundResource(R.drawable.background_gradient);
        MaterialUi.safeArea(this);

        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        addView(scroll, new LayoutParams(MATCH, MATCH));
        FrameLayout holder = new FrameLayout(context);
        int gutter = Math.max(inset, dp(width - 820) / 2);
        holder.setPadding(gutter, inset, gutter, inset);
        scroll.addView(holder, new ScrollView.LayoutParams(MATCH, WRAP));

        LinearLayout content = column();
        holder.addView(content, new LayoutParams(MATCH, WRAP, Gravity.CENTER));
        LinearLayout header = new LinearLayout(context);
        header.setOrientation(narrow ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        content.addView(header, new LinearLayout.LayoutParams(MATCH, WRAP));

        LinearLayout brand = row();
        header.addView(brand, narrow ? new LinearLayout.LayoutParams(MATCH, WRAP)
                : new LinearLayout.LayoutParams(0, WRAP, 1f));
        ImageView gauge = new ImageView(context);
        gauge.setImageResource(R.drawable.art_speed);
        gauge.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        int gaugeSize = dp(compact ? 44 : 64);
        gauge.setBackgroundResource(R.drawable.panel);
        gauge.setBackgroundTintList(ColorStateList.valueOf(color(R.color.mop_sky)));
        int rim = space(R.dimen.space_related);
        gauge.setPadding(rim, rim, rim, rim);
        brand.addView(gauge, new LinearLayout.LayoutParams(gaugeSize, gaugeSize));
        TextView title = label(compact ? R.style.Type_Section : R.style.Type_Headline);
        title.setText(R.string.speed_title);
        MaterialUi.heading(title);
        spaceLeft(brand, title, 12);
        LinearLayout connection = row();
        connection.setBackgroundResource(R.drawable.panel);
        int side = space(R.dimen.space_panel);
        connection.setPadding(side, rim, side, rim);
        addSpaced(header, connection, WRAP, narrow ? 8 : 0);
        networkIcon = new ImageView(context);
        networkIcon.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        connection.addView(networkIcon, new LinearLayout.LayoutParams(dp(18), dp(18)));
        network = label(compact ? R.style.Type_Small : R.style.Type_Support);
        network.setId(R.id.speed_network);
        spaceLeft(connection, network, 6);

        readings = column();
        addSpaced(content, readings, MATCH, compact ? 16 : 24);
        LinearLayout status = narrow ? column() : row();
        readings.addView(status, new LinearLayout.LayoutParams(MATCH, WRAP));
        stage = label(compact ? R.style.Type_Label : R.style.Type_Title);
        stage.setId(R.id.speed_stage);
        stage.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        status.addView(stage, narrow ? new LinearLayout.LayoutParams(MATCH, WRAP)
                : new LinearLayout.LayoutParams(0, WRAP, 1f));
        TextView provider = label(compact ? R.style.Type_Caption : R.style.Type_Small);
        provider.setText(R.string.speed_provider);
        if (narrow) addSpaced(status, provider, WRAP, 4);
        else spaceLeft(status, provider, 8);

        LinearLayout timeline = row();
        addSpaced(readings, timeline, MATCH, 12);
        timeline.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        for (int i = 0; i < segments.length; i++) {
            segments[i] = new View(context);
            segments[i].setBackgroundResource(R.drawable.panel);
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(0, dp(8), 1f);
            size.setMarginStart(i == 0 ? 0 : dp(6));
            timeline.addView(segments[i], size);
        }

        LinearLayout table = new LinearLayout(context);
        table.setOrientation(narrow ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        table.setBaselineAligned(false);
        addSpaced(readings, table, MATCH, 16);
        download = metric(table, R.string.speed_download, R.drawable.speed_screen_download,
                R.id.speed_download_value, R.string.speed_mbps, R.drawable.panel_first, R.color.cleaning_mint);
        upload = metric(table, R.string.speed_upload, R.drawable.speed_screen_upload,
                R.id.speed_upload_value, R.string.speed_mbps, R.drawable.panel, R.color.mop_sky);
        ping = metric(table, R.string.speed_ping, R.drawable.speed_screen_ping,
                R.id.speed_ping_value, R.string.speed_ms, R.drawable.panel_last, R.color.gate_sand);

        error = stacked ? column() : row();
        error.setBackgroundResource(R.drawable.sheet);
        error.setPadding(inset, inset, inset, inset);
        error.setMinimumHeight(dp(compact ? 116 : 148));
        addSpaced(content, error, MATCH, compact ? 16 : 24);
        errorIcon = new ImageView(context);
        errorIcon.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        int errorIconSize = dp(narrow ? 32 : 40);
        error.addView(errorIcon, new LinearLayout.LayoutParams(errorIconSize, errorIconSize));
        LinearLayout errorText = column();
        LinearLayout.LayoutParams errorTextSize = stacked ? new LinearLayout.LayoutParams(MATCH, WRAP)
                : new LinearLayout.LayoutParams(0, WRAP, 1f);
        if (stacked) errorTextSize.topMargin = space(R.dimen.space_related);
        else errorTextSize.setMarginStart(space(R.dimen.space_panel));
        error.addView(errorText, errorTextSize);
        errorTitle = label(compact ? R.style.Type_Label : R.style.Type_Title);
        errorTitle.setId(R.id.speed_error_title);
        errorTitle.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        errorText.addView(errorTitle, new LinearLayout.LayoutParams(MATCH, WRAP));
        errorCopy = label(compact ? R.style.Type_Small : R.style.Type_Body);
        errorCopy.setId(R.id.speed_error_copy);
        addSpaced(errorText, errorCopy, MATCH, 8);

        LinearLayout footer = new LinearLayout(context);
        footer.setOrientation(readingWidth < 540 ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        addSpaced(content, footer, MATCH, 16);
        cancel = button(footer, R.id.speed_cancel, R.string.speed_cancel, R.drawable.speed_screen_close, 0, onCancel);
        retry = button(footer, R.id.speed_retry, R.string.speed_retry, R.drawable.speed_screen_retry, 0, onRetry);
        back = button(footer, R.id.speed_back, R.string.speed_back, R.drawable.speed_screen_back, 8, onBack);
        styleCommand(cancel, Command.CANCEL);
        cancel.setMinimumHeight(space(R.dimen.target_cancel));
        cancel.setMinimumWidth(space(R.dimen.target_cancel));
        running();
    }

    void connection(SpeedConnection current) {
        network.setText(current.label());
        int icon = switch (current.transport()) {
            case WIFI -> R.drawable.speed_screen_wifi;
            case CELLULAR -> R.drawable.speed_screen_cell;
            case NONE -> R.drawable.speed_screen_offline;
            default -> NONE;
        };
        networkIcon.setVisibility(icon == NONE ? GONE : VISIBLE);
        if (icon != NONE) {
            networkIcon.setImageResource(icon);
            networkIcon.setImageTintList(ColorStateList.valueOf(color(R.color.md_instrument)));
        }
    }

    void running() {
        boolean wasFocused = retry.hasFocus() || back.hasFocus();
        readings.setVisibility(VISIBLE);
        error.setVisibility(GONE);
        cancel.setVisibility(VISIBLE);
        retry.setVisibility(GONE);
        back.setVisibility(GONE);
        metrics(null, null, null);
        stage(0);
        if (wasFocused) cancel.requestFocus();
    }

    void stage(int current) {
        int text = switch (current) {
            case 1 -> R.string.speed_ping_running;
            case 2 -> R.string.speed_download_running;
            case 3 -> R.string.speed_upload_running;
            case 4 -> R.string.speed_result;
            default -> R.string.speed_connecting;
        };
        if (!getResources().getText(text).equals(stage.getText())) stage.setText(text);
        for (int i = 0; i < segments.length; i++) {
            int tone = i < current ? R.color.md_primary
                    : i == current ? R.color.md_instrument : R.color.md_outline_variant;
            segments[i].setBackgroundTintList(ColorStateList.valueOf(color(tone)));
        }
        recolor(download, current == 2);
        recolor(upload, current == 3);
        recolor(ping, current == 1);
    }

    void metrics(Double down, Double up, Double roundTripMs) {
        renderMetric(download, down == null ? null : speedFormat.format(down / 1_000_000));
        renderMetric(upload, up == null ? null : speedFormat.format(up / 1_000_000));
        renderMetric(ping, roundTripMs == null ? null : pingFormat.format(roundTripMs));
    }

    void result() {
        stage(4);
        footer(false);
    }

    void error(int title, int copy, boolean ready) {
        readings.setVisibility(GONE);
        error.setVisibility(VISIBLE);
        errorTitle.setText(title);
        errorCopy.setText(copy);
        int ink = color(ready ? R.color.md_on_primary_container : R.color.md_on_error_container);
        int surface = color(ready ? R.color.md_primary_container : R.color.md_error_container);
        error.setBackgroundTintList(ColorStateList.valueOf(surface));
        errorTitle.setTextColor(ink);
        errorCopy.setTextColor(ink);
        errorIcon.setImageResource(ready ? R.drawable.speed_screen_ready : R.drawable.speed_screen_offline);
        errorIcon.setImageTintList(ColorStateList.valueOf(ink));
        footer(true);
    }

    private void footer(boolean failed) {
        boolean wasFocused = cancel.hasFocus();
        cancel.setVisibility(GONE);
        retry.setVisibility(VISIBLE);
        back.setVisibility(VISIBLE);
        retry.setText(failed ? R.string.speed_retry : R.string.speed_repeat);
        styleCommand(retry, failed ? Command.PRIMARY : Command.SECONDARY);
        styleCommand(back, failed ? Command.SECONDARY : Command.PRIMARY);
        if (wasFocused) (failed ? retry : back).requestFocus();
    }

    private void renderMetric(Metric metric, String result) {
        // Keep units in the same accessible reading. Long figures can reflow
        // instead of pushing a separate units view out of the metric column.
        CharSequence digits = result == null ? getResources().getText(R.string.speed_empty) : result;
        var reading = new SpannableStringBuilder(digits).append(' ');
        int start = reading.length();
        reading.append(getResources().getText(metric.unit));
        reading.setSpan(metric.unitStyle, start, reading.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        metric.value.setText(reading);
        metric.value.setTextColor(color(result == null ? R.color.md_on_variant : R.color.md_on_surface));
    }

    private void recolor(Metric metric, boolean active) {
        metric.cell.setBackgroundTintList(ColorStateList.valueOf(color(
                active ? R.color.md_primary_container : R.color.md_high)));
        int color = color(active ? R.color.md_on_primary_container : metric.accent);
        metric.label.setTextColor(color);
        Drawable[] icons = metric.label.getCompoundDrawablesRelative();
        if (icons[0] != null) icons[0].setTint(color);
    }

    private record Metric(LinearLayout cell, TextView label, TextView value, int unit,
                          TextAppearanceSpan unitStyle, int accent) { }

    private Metric metric(LinearLayout table, int name, int icon, int valueId, int unit, int shape, int accent) {
        boolean inline = narrow && !stacked;
        LinearLayout cell = inline ? row() : column();
        cell.setBackgroundResource(shape);
        cell.setGravity(Gravity.CENTER_VERTICAL);
        int horizontal = space(compact ? R.dimen.space_row : R.dimen.space_panel);
        int vertical = space(compact ? R.dimen.space_row : R.dimen.space_section);
        cell.setPadding(horizontal, vertical, horizontal, vertical);
        var cellSize = narrow ? new LinearLayout.LayoutParams(MATCH, WRAP)
                : new LinearLayout.LayoutParams(0, MATCH, 1f);
        if (table.getChildCount() > 0) {
            if (narrow) cellSize.topMargin = space(R.dimen.space_related);
            else cellSize.setMarginStart(space(R.dimen.space_related));
        }
        table.addView(cell, cellSize);

        TextView metricLabel = label(compact ? R.style.Type_Small : R.style.Type_Message);
        metricLabel.setText(name);
        metricLabel.setLabelFor(valueId);
        withIcon(metricLabel, icon, color(R.color.md_on_variant));
        cell.addView(metricLabel, inline ? new LinearLayout.LayoutParams(0, WRAP, 1f)
                : new LinearLayout.LayoutParams(MATCH, WRAP));
        TextView value = label(compact ? R.style.Type_ReadingCompact : R.style.Type_Reading);
        value.setId(valueId);
        if (inline) {
            value.setGravity(Gravity.END);
            cell.addView(value, new LinearLayout.LayoutParams(0, WRAP, 1f));
        } else {
            addSpaced(cell, value, MATCH, stacked ? 4 : 8);
        }
        TextAppearanceSpan unitStyle = new TextAppearanceSpan(getContext(),
                compact ? R.style.Type_Small : R.style.Type_Support);
        return new Metric(cell, metricLabel, value, unit, unitStyle, accent);
    }

    private Button button(LinearLayout parent, int id, int text, int icon, int margin, Runnable click) {
        Button button = new Button(getContext());
        button.setId(id);
        button.setTag(icon);
        button.setText(text);
        button.setOnClickListener(view -> click.run());
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(WRAP, WRAP);
        if (parent.getOrientation() == LinearLayout.VERTICAL) size.topMargin = dp(margin);
        else size.setMarginStart(dp(margin));
        parent.addView(button, size);
        return button;
    }

    private void styleCommand(Button button, Command role) {
        MaterialUi.command(button, role);
        withIcon(button, (int) button.getTag(), button.getCurrentTextColor());
    }

    private void withIcon(TextView text, int icon, int tint) {
        Drawable picture = getContext().getDrawable(icon).mutate();
        picture.setTint(tint);
        picture.setBounds(0, 0, dp(20), dp(20));
        text.setCompoundDrawablesRelative(picture, null, null, null);
        text.setCompoundDrawablePadding(space(R.dimen.space_related));
    }

    private TextView label(int appearance) {
        TextView text = new TextView(getContext());
        text.setTextAppearance(appearance);
        return text;
    }

    private int color(int role) {
        return getContext().getColor(role);
    }

    private int space(int role) {
        return getResources().getDimensionPixelSize(role);
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(getContext());
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }

    private LinearLayout column() {
        LinearLayout column = new LinearLayout(getContext());
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    private void spaceLeft(LinearLayout group, View child, int margin) {
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(WRAP, WRAP);
        size.setMarginStart(dp(margin));
        group.addView(child, size);
    }

    private void addSpaced(LinearLayout group, View child, int width, int margin) {
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(width, WRAP);
        size.topMargin = dp(margin);
        group.addView(child, size);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
