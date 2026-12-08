package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.chat;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ReplacementSpan;
import androidx.core.content.ContextCompat;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * 3DY-Tube: inline Material icon (e.g. thumb up) sized to the surrounding text and tinted with its color.
 */
public class TdyIconSpan extends ReplacementSpan {
    private final Drawable mDrawable;

    private TdyIconSpan(Drawable drawable) {
        mDrawable = drawable.mutate();
    }

    /** Icon as a one-char CharSequence, to concat with text. */
    public static CharSequence icon(Context context, int drawableResId) {
        Drawable drawable = ContextCompat.getDrawable(context, drawableResId);
        SpannableString s = new SpannableString(" ");
        if (drawable != null) {
            s.setSpan(new TdyIconSpan(drawable), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return s;
    }

    public static CharSequence thumbUp(Context context) {
        return icon(context, R.drawable.tdy_ic_thumb_up_outline);
    }

    public static CharSequence thumbDown(Context context) {
        return icon(context, R.drawable.tdy_ic_thumb_down_outline);
    }

    private int size(Paint paint) {
        return Math.round(paint.getTextSize() * 1.1f);
    }

    @Override
    public int getSize(Paint paint, CharSequence text, int start, int end, Paint.FontMetricsInt fm) {
        return size(paint);
    }

    @Override
    public void draw(Canvas canvas, CharSequence text, int start, int end, float x, int top, int y, int bottom, Paint paint) {
        int size = size(paint);
        Paint.FontMetricsInt fm = paint.getFontMetricsInt();
        // center on the text (between ascent and descent around the baseline)
        int iconTop = y + (fm.ascent + fm.descent) / 2 - size / 2;
        mDrawable.setBounds(0, 0, size, size);
        mDrawable.setColorFilter(paint.getColor(), PorterDuff.Mode.SRC_IN);
        canvas.save();
        canvas.translate(x, iconTop);
        mDrawable.draw(canvas);
        canvas.restore();
    }
}
