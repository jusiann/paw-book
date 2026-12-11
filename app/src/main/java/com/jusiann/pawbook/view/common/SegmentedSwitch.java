package com.jusiann.pawbook.view.common;

import android.content.Context;
import android.content.res.ColorStateList;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;

import com.jusiann.pawbook.R;

import java.util.function.IntConsumer;

public class SegmentedSwitch extends FrameLayout {
    public static final long SLIDE_MS = 220;

    private final View thumb;
    private final LinearLayout row;
    private IntConsumer onChanged;
    private int selected;

    public SegmentedSwitch(Context context, AttributeSet attrs) {
        super(context, attrs);
        setBackgroundResource(R.drawable.bg_segment);
        int inset = getResources().getDimensionPixelSize(R.dimen.space_xs);
        setPadding(inset, inset, inset, inset);

        thumb = new View(context);
        thumb.setBackgroundResource(R.drawable.bg_segment_thumb);
        addView(thumb, new LayoutParams(0, 0));
        row = new LinearLayout(context);
        addView(row, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        row.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> placeThumb());
    }

    // SETUP
    public void setIcons(int[] iconRes, int[] descriptionRes) {
        row.removeAllViews();
        int size = getResources().getDimensionPixelSize(R.dimen.segment_size);
        int padding = getResources().getDimensionPixelSize(R.dimen.space_s) + 2;
        for (int i = 0; i < iconRes.length; i++) {
            ImageView icon = new ImageView(getContext());
            icon.setImageResource(iconRes[i]);
            icon.setPadding(padding, padding, padding, padding);
            icon.setContentDescription(getContext().getString(descriptionRes[i]));
            addSegment(icon, new LinearLayout.LayoutParams(size, size));
        }
        updateColors();
    }

    public void setLabels(CharSequence... labels) {
        if (row.getChildCount() == labels.length) {
            for (int i = 0; i < labels.length; i++)
                ((TextView) row.getChildAt(i)).setText(labels[i]);
            return;
        }
        row.removeAllViews();
        int height = getResources().getDimensionPixelSize(R.dimen.segment_size);
        for (CharSequence label : labels) {
            TextView text = new TextView(getContext());
            text.setText(label);
            text.setGravity(Gravity.CENTER);
            text.setTextAppearance(R.style.TextAppearance_PawBook_Segment);
            text.setMaxLines(1);
            addSegment(text, new LinearLayout.LayoutParams(0, height, 1));
        }
        updateColors();
    }

    private void addSegment(View segment, LinearLayout.LayoutParams params) {
        int index = row.getChildCount();
        segment.setClickable(true);
        segment.setFocusable(true);
        segment.setOnClickListener(e -> select(index));
        row.addView(segment, params);
    }

    public void setOnChanged(IntConsumer onChanged) {
        this.onChanged = onChanged;
    }

    // SELECTION
    public int getSelectedIndex() {
        return selected;
    }

    public void setSelectedIndex(int index) {
        if (index == selected)
            return;
        selected = index;
        updateColors();
        placeThumb();
    }

    private void select(int index) {
        if (index == selected)
            return;
        selected = index;
        updateColors();
        View target = row.getChildAt(index);
        thumb.animate().translationX(target.getLeft()).setDuration(SLIDE_MS).start();
        if (onChanged != null)
            onChanged.accept(index);
    }

    private void placeThumb() {
        View target = row.getChildAt(selected);
        if (target == null || target.getWidth() == 0)
            return;
        LayoutParams params = (LayoutParams) thumb.getLayoutParams();
        if (params.width != target.getWidth() || params.height != target.getHeight()) {
            params.width = target.getWidth();
            params.height = target.getHeight();
            thumb.setLayoutParams(params);
        }
        thumb.animate().cancel();
        thumb.setTranslationX(target.getLeft());
    }

    private void updateColors() {
        for (int i = 0; i < row.getChildCount(); i++) {
            View segment = row.getChildAt(i);
            int color = ContextCompat.getColor(getContext(), i == selected ? R.color.ink : R.color.ink_muted);
            if (segment instanceof ImageView)
                ImageViewCompat.setImageTintList((ImageView) segment, ColorStateList.valueOf(color));
            else
                ((TextView) segment).setTextColor(color);
            segment.setSelected(i == selected);
        }
    }
}
