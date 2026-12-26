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

    enum Command { PRIMARY, SECONDARY, TEXT }

    static void command(Button button, Command role) {
        button.setBackgroundResource(switch (role) {
            case PRIMARY -> R.drawable.button_primary;
            case SECONDARY -> R.drawable.button_secondary;
            case TEXT -> R.drawable.button_text;
        });
        button.setTextColor(button.getContext().getColorStateList(switch (role) {
            case PRIMARY -> R.color.command_primary;
            case SECONDARY -> R.color.command_secondary;
            case TEXT -> R.color.command_text;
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

    static boolean stackTiles(int widthDp, float fontScale) {
        return widthDp < 600 * Math.max(1f, fontScale);
    }

    /** Keep each label beside its photograph when four columns would split words. */
    static void tile(LinearLayout tile, boolean stacked) {
        var res = tile.getResources();
        int gap = res.getDimensionPixelSize(R.dimen.space_row);
        int size = res.getDimensionPixelSize(stacked ? R.dimen.tile_art_inline : R.dimen.tile_art);
        tile.setMinimumHeight(stacked ? size + tile.getPaddingTop() + tile.getPaddingBottom()
                : res.getDimensionPixelSize(R.dimen.tile_min));
        tile.setOrientation(stacked ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        View art = tile.getChildAt(0);
        art.setLayoutParams(new LinearLayout.LayoutParams(stacked ? size : LinearLayout.LayoutParams.MATCH_PARENT, size));
        TextView title = (TextView) tile.getChildAt(1);
        LinearLayout.LayoutParams label = (LinearLayout.LayoutParams) title.getLayoutParams();
        label.setMarginStart(stacked ? gap : 0);
        label.topMargin = stacked ? 0 : gap;
        title.setGravity(stacked ? android.view.Gravity.START : android.view.Gravity.CENTER);
        title.setLayoutParams(label);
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
