// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import io.github.juanmacasado.musicvisualizer.core.Options;

/** Only this owned layer is modified; SystemUI wallpaper and scrim properties are untouched. */
public final class ArtworkView extends FrameLayout {
    private final ImageView image;
    private final View dim;
    private Bitmap current;

    public ArtworkView(Context context) {
        super(context);
        setClickable(false);
        setFocusable(false);
        image = new ImageView(context);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        dim = new View(context);
        dim.setBackgroundColor(0xff000000);
        addView(image, new LayoutParams(-1, -1));
        addView(dim, new LayoutParams(-1, -1));
    }

    public void configure(Options o) {
        image.setRenderEffect(
                o.blur == 0
                        ? null
                        : RenderEffect.createBlurEffect(o.blur, o.blur, Shader.TileMode.CLAMP));
        dim.setAlpha(o.dim / 100f);
    }

    public void setBitmap(Bitmap bitmap) {
        if (current != bitmap) {
            current = bitmap;
            image.setImageBitmap(bitmap);
        }
        setVisibility(bitmap == null ? GONE : VISIBLE);
    }

    public void clear() {
        current = null;
        image.setImageDrawable(null);
        setVisibility(GONE);
    }
}
