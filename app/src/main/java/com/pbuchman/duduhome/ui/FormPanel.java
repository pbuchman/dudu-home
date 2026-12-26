package com.pbuchman.duduhome.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.LinearLayout;

/** One readable column inside the activity's scrolling and secure-window boundary. */
public final class FormPanel extends LinearLayout {
    public FormPanel(Context context, AttributeSet attrs) { super(context, attrs); }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int limit = Math.round(600 * getResources().getDisplayMetrics().density);
        super.onMeasure(MeasureSpec.makeMeasureSpec(Math.min(limit, MeasureSpec.getSize(widthSpec)),
                MeasureSpec.EXACTLY), heightSpec);
    }
}
