package com.pbuchman.duduhome.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import com.pbuchman.duduhome.R;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

/** A single scroll owner for home, forms and action screens. Only the menu uses two zones. */
public final class MenuViewport extends ScrollView {
    private LinearLayout menu, header, zones, actions, shortcuts;
    private View footer;
    private ViewGroup host;

    public MenuViewport(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override protected void onFinishInflate() {
        super.onFinishInflate();
        menu = findViewById(R.id.menu_content);
        header = findViewById(R.id.menu_header);
        zones = findViewById(R.id.menu_zones);
        actions = findViewById(R.id.action_tiles);
        shortcuts = findViewById(R.id.navigation_tiles);
        footer = findViewById(R.id.menu_footer);
        View idle = findViewById(R.id.menu_idle);
        host = findViewById(R.id.automation_progress_host);
        host.setOnHierarchyChangeListener(new OnHierarchyChangeListener() {
            @Override public void onChildViewAdded(View parent, View child) {
                idle.setVisibility(INVISIBLE);
            }
            @Override public void onChildViewRemoved(View parent, View child) {
                if (host.getChildCount() == 0) idle.setVisibility(VISIBLE);
            }
        });
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        if (menu.getVisibility() == VISIBLE) {
            // The root has already deducted insets. A child of ScrollView gets unbounded height,
            // so decide here, before the first frame and without reparenting focused buttons.
            View page = getChildAt(0);
            int width = MeasureSpec.getSize(widthSpec) - page.getPaddingLeft() - page.getPaddingRight();
            int height = MeasureSpec.getSize(heightSpec) - page.getPaddingTop() - page.getPaddingBottom();
            arrange(Math.max(1, width), height);
        }
        super.onMeasure(widthSpec, heightSpec);
    }

    private void arrange(int width, int height) {
        int rowGap = px(R.dimen.space_row);
        int columnGap = px(R.dimen.space_section);
        int left = (width - columnGap) * 3 / 5;
        int right = width - columnGap - left;
        float scale = Math.max(1f, getResources().getConfiguration().fontScale);
        header.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        // The radio reserves the same space for idle, progress and cancellation. The
        // banner already has a scrollable message body for exceptionally long text.
        int available = height - header.getMeasuredHeight() - footer.getMinimumHeight()
                - params(zones).topMargin - params(footer).topMargin;
        boolean wide = width >= px(R.dimen.menu_two_zone_width) * scale
                && available >= 2 * px(R.dimen.tile_min) * scale + rowGap
                && shortcutsFit(right, available);
        host.getLayoutParams().height = wide ? footer.getMinimumHeight() : WRAP_CONTENT;
        zones.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        zones.getLayoutParams().height = wide ? available : WRAP_CONTENT;
        params(actions).width = wide ? left : MATCH_PARENT;
        params(actions).height = wide ? MATCH_PARENT : WRAP_CONTENT;
        params(shortcuts).width = wide ? right : MATCH_PARENT;
        params(shortcuts).height = wide ? MATCH_PARENT : WRAP_CONTENT;
        MaterialUi.startMargin(shortcuts, wide ? columnGap : 0);
        params(shortcuts).topMargin = wide ? 0 : columnGap;

        for (int i = 0; i < actions.getChildCount(); i++) {
            LinearLayout row = (LinearLayout) actions.getChildAt(i);
            row.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
            params(row).height = wide ? 0 : WRAP_CONTENT;
            params(row).weight = wide ? 1 : 0;
            for (int j = 0; j < row.getChildCount(); j++) {
                LinearLayout tile = (LinearLayout) row.getChildAt(j);
                MaterialUi.tile(tile, !wide);
                LinearLayout.LayoutParams size = params(tile);
                size.width = wide ? 0 : MATCH_PARENT;
                size.height = wide ? MATCH_PARENT : WRAP_CONTENT;
                size.weight = wide ? 1 : 0;
                MaterialUi.startMargin(tile, wide && j > 0 ? rowGap : 0);
                size.topMargin = !wide && j > 0 ? rowGap : 0;
            }
        }
        for (int i = 0; i < shortcuts.getChildCount(); i++) {
            LinearLayout.LayoutParams size = params(shortcuts.getChildAt(i));
            size.height = wide ? 0 : WRAP_CONTENT;
            size.weight = wide ? 1 : 0;
        }
    }

    private boolean shortcutsFit(int width, int height) {
        int count = shortcuts.getChildCount();
        int tallest = 0;
        for (int i = 0; i < count; i++) {
            View child = shortcuts.getChildAt(i);
            height -= params(child).topMargin;
            child.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            tallest = Math.max(tallest, child.getMeasuredHeight());
        }
        return count > 0 && tallest * count <= height;
    }

    private int px(int id) { return getResources().getDimensionPixelSize(id); }
    private static LinearLayout.LayoutParams params(View view) {
        return (LinearLayout.LayoutParams) view.getLayoutParams();
    }
}
