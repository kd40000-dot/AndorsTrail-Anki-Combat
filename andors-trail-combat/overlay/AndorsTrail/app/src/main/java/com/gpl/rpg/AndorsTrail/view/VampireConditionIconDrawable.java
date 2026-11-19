package com.gpl.rpg.AndorsTrail.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.util.DisplayMetrics;

import com.gpl.rpg.AndorsTrail.R;
import com.gpl.rpg.AndorsTrail.util.ThemeHelper;

/**
 * The actual 40dp crimson skill vector with a native-style numeric corner badge.
 * Used by the player condition bar, without replacing icons for other conditions.
 * The badge is rounds for Predator's Senses and remaining hits for Crimson Claws.
 */
final class VampireConditionIconDrawable extends Drawable {
    private final Drawable skillIcon;
    private final String count;
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;

    VampireConditionIconDrawable(Context context, int skillIconRes, String count) {
        this.skillIcon = context.getResources().getDrawable(skillIconRes).mutate();
        this.count = count;
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        density = dm.density;
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        textPaint.setTextSize(14f * dm.scaledDensity);
        textPaint.setColor(ThemeHelper.getThemeColor(context, R.attr.ui_theme_dialogue_light_color));
        textPaint.setTextAlign(Paint.Align.RIGHT);
        backgroundPaint.setColor(Color.argb(225, 16, 12, 22));
    }

    @Override public void draw(Canvas canvas) {
        Rect b = getBounds();
        skillIcon.setBounds(b);
        skillIcon.draw(canvas);
        if (count == null || count.isEmpty()) return;

        float pad = 2.5f * density;
        float textWidth = textPaint.measureText(count);
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float textHeight = fm.descent - fm.ascent;
        float x = b.right - 2f * density;
        float baseline = b.bottom - 2f * density - fm.descent;
        float top = baseline + fm.ascent - pad / 2f;
        float left = x - textWidth - pad * 2f;
        float bottom = baseline + fm.descent + pad / 2f;
        canvas.drawRoundRect(new RectF(left, top, b.right, bottom),
                2f * density, 2f * density, backgroundPaint);
        canvas.drawText(count, x - pad / 2f, baseline, textPaint);
    }

    @Override public int getIntrinsicWidth() { return skillIcon.getIntrinsicWidth(); }
    @Override public int getIntrinsicHeight() { return skillIcon.getIntrinsicHeight(); }
    @Override public void setAlpha(int alpha) {
        skillIcon.setAlpha(alpha);
        textPaint.setAlpha(alpha);
        backgroundPaint.setAlpha((225 * alpha) / 255);
    }
    @Override public void setColorFilter(ColorFilter filter) {
        skillIcon.setColorFilter(filter);
        textPaint.setColorFilter(filter);
    }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
