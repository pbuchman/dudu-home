package com.pbuchman.duduhome.ui;

import android.os.Build;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.pbuchman.duduhome.R;

/** Presentation only. Activity/overlay owners retain state, navigation and callbacks. */
final class MaterialUi {
    private MaterialUi() { }

    enum Command { PRIMARY, SECONDARY, TEXT, CANCEL }

    static void command(Button button, Command role) {
        button.setBackgroundResource(switch (role) {
            case PRIMARY -> R.drawable.button_primary;
            case SECONDARY -> R.drawable.button_secondary;
            case TEXT -> R.drawable.button_text;
            case CANCEL -> R.drawable.button_cancel;
        });
        button.setTextColor(button.getContext().getColorStateList(switch (role) {
            case PRIMARY -> R.color.command_primary;
            case SECONDARY -> R.color.command_secondary;
            case TEXT -> R.color.command_text;
            case CANCEL -> R.color.command_cancel;
        }));
    }

    /** TextAppearance rounds to whole pixels. Preserve fractional street metrics and scaled wrapping. */
    static void preciseType(TextView row, int appearance) {
        row.setTextAppearance(appearance);
        var type = row.getContext().obtainStyledAttributes(appearance, new int[]{android.R.attr.textSize});
        try {
            row.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, type.getDimension(0, row.getTextSize()));
        } finally {
            type.recycle();
        }
    }

    static void heading(TextView title) {
        if (Build.VERSION.SDK_INT >= 28) title.setAccessibilityHeading(true);
    }

    /** A single focus and description for a command, including decorative art and caption. */
    static void buttonSemantics(View tile) {
        tile.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View host, android.view.accessibility.AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName(Button.class.getName());
            }
        });
    }

    /** Let the illustration use the space left by the caption, or sit beside it in a list. */
    static void tile(LinearLayout tile, boolean stacked) {
        var res = tile.getResources();
        int gap = res.getDimensionPixelSize(R.dimen.space_row);
        int size = res.getDimensionPixelSize(R.dimen.tile_art_inline);
        tile.setOrientation(stacked ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        int minimum = stacked ? size + tile.getPaddingTop() + tile.getPaddingBottom()
                : res.getDimensionPixelSize(R.dimen.tile_min);
        if (tile.getMinimumHeight() != minimum) tile.setMinimumHeight(minimum);
        LinearLayout.LayoutParams art = (LinearLayout.LayoutParams) tile.getChildAt(0).getLayoutParams();
        art.width = stacked ? size : LinearLayout.LayoutParams.MATCH_PARENT;
        art.height = stacked ? size : 0;
        art.weight = stacked ? 0 : 1;
        TextView title = (TextView) tile.getChildAt(1);
        LinearLayout.LayoutParams label = (LinearLayout.LayoutParams) title.getLayoutParams();
        startMargin(title, stacked ? gap : 0);
        label.topMargin = stacked ? 0 : gap;
        title.setGravity(stacked ? android.view.Gravity.START : android.view.Gravity.CENTER);
    }

    /** Resolve an in-place margin change during measurement, without requesting a second layout. */
    static void startMargin(View view, int margin) {
        var params = (android.view.ViewGroup.MarginLayoutParams) view.getLayoutParams();
        params.setMarginStart(margin);
        params.resolveLayoutDirection(view.getLayoutDirection());
    }

    static void confirm(View icon) {
        icon.animate().cancel();
        icon.setScaleX(1f);
        icon.setScaleY(1f);
        icon.setAlpha(1f);
        if (!android.animation.ValueAnimator.areAnimatorsEnabled()) return;
        icon.setAlpha(.65f);
        icon.setScaleX(.94f);
        icon.setScaleY(.94f);
        icon.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(160L)
                .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
    }

    static void header(LinearLayout row, Button action, boolean narrow) {
        var config = row.getResources().getConfiguration();
        boolean stack = narrow || config.screenWidthDp < 420 * config.fontScale;
        row.setOrientation(stack ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        for (int i = 0; i < row.getChildCount(); i++) {
            View child = row.getChildAt(i);
            if (child == action || child instanceof android.widget.ImageView) continue;
            LinearLayout.LayoutParams size = (LinearLayout.LayoutParams) child.getLayoutParams();
            size.width = stack ? LinearLayout.LayoutParams.MATCH_PARENT : 0;
            size.weight = stack ? 0 : 1;
            size.setMarginStart(stack ? 0 : row.getResources().getDimensionPixelSize(R.dimen.space_panel));
            child.setLayoutParams(size);
        }
    }

    static void actions(LinearLayout row) {
        var config = row.getResources().getConfiguration();
        boolean stack = config.screenWidthDp < 420 * config.fontScale;
        row.setOrientation(stack ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        int gap = row.getResources().getDimensionPixelSize(R.dimen.space_row);
        View last = row.getChildAt(1);
        LinearLayout.LayoutParams size = (LinearLayout.LayoutParams) last.getLayoutParams();
        size.setMarginStart(stack ? 0 : gap);
        size.topMargin = stack ? gap : 0;
        last.setLayoutParams(size);
    }

    /** Target 36 draws edge-to-edge on API 35+. Apply safe space just once at the root. */
    static void safeArea(View root) {
        if (Build.VERSION.SDK_INT < 35) return;
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            var safe = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout()
                    | WindowInsets.Type.ime());
            view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            return insets;
        });
        root.requestApplyInsets();
    }
}
