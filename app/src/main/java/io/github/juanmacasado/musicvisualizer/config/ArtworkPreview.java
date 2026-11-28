// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.config;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.view.View;
import android.widget.FrameLayout;

/** A built-in sample lets users adjust blur and dim without exposing the active album artwork. */
@SuppressLint("ViewConstructor") // Created in code only, never inflated from XML.
final class ArtworkPreview extends FrameLayout {
    private final ColorSample sample;
    private final View dimLayer;
    private int blur;

    ArtworkPreview(Context context, int blur, int dim) {
        super(context);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        sample = new ColorSample(context);
        addView(sample, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        dimLayer = new View(context);
        dimLayer.setBackgroundColor(Color.BLACK);
        addView(dimLayer, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        this.blur = blur;
        setDim(dim);
    }

    void setBlur(int value) {
        blur = value;
        applyBlur();
    }

    void setDim(int value) {
        dimLayer.setAlpha(value / 100f);
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        applyBlur();
    }

    private void applyBlur() {
        float displayWidth = Math.max(getWidth(), getResources().getDisplayMetrics().widthPixels);
        float radius = displayWidth > 0 ? blur * getWidth() / displayWidth : 0f;
        sample.setRenderEffect(
                radius > 0f
                        ? RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP)
                        : null);
    }

    private static final class ColorSample extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private Shader gradient;

        ColorSample(Context context) {
            super(context);
        }

        @Override
        protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
            gradient =
                    new LinearGradient(
                            0,
                            height,
                            width,
                            0,
                            new int[] {0xff123244, 0xff33736d, 0xff171c37},
                            null,
                            Shader.TileMode.CLAMP);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float width = getWidth();
            float height = getHeight();
            paint.setShader(gradient);
            canvas.drawRect(0, 0, width, height, paint);
            paint.setShader(null);
            paint.setColor(0xffecbe8a);
            canvas.drawCircle(width * .24f, height * .42f, height * .30f, paint);
            paint.setColor(0xff78cfb6);
            canvas.drawCircle(width * .76f, height * .98f, height * .52f, paint);
            paint.setColor(0xff263f56);
            canvas.drawCircle(width * .76f, height * .98f, height * .28f, paint);
            paint.setColor(0xffb1e1c9);
            float bar = Math.max(2, height * .024f);
            for (int i = 0; i < 6; i++) {
                float x = width * .49f + i * height * .06f;
                float y = height * (.36f - (i % 3) * .055f);
                canvas.drawRoundRect(x, y, x + bar, height * .56f, bar / 2, bar / 2, paint);
            }
        }
    }
}
