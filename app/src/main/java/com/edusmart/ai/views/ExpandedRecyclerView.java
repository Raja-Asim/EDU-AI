
package com.edusmart.ai.views;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

public class ExpandedRecyclerView extends RecyclerView {

    public ExpandedRecyclerView(@NonNull Context context) {
        super(context);
        init();
    }

    public ExpandedRecyclerView(
            @NonNull Context context,
            @Nullable AttributeSet attrs
    ) {
        super(context, attrs);
        init();
    }

    public ExpandedRecyclerView(
            @NonNull Context context,
            @Nullable AttributeSet attrs,
            int defStyleAttr
    ) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        setNestedScrollingEnabled(false);
        setHasFixedSize(false);
        setItemAnimator(null);
        setOverScrollMode(View.OVER_SCROLL_NEVER);
        setClipToPadding(false);
    }

    @Override
    protected void onMeasure(
            int widthMeasureSpec,
            int heightMeasureSpec
    ) {
        int expandedHeightSpec = MeasureSpec.makeMeasureSpec(
                Integer.MAX_VALUE >> 2,
                MeasureSpec.AT_MOST
        );

        super.onMeasure(widthMeasureSpec, expandedHeightSpec);
    }
}
