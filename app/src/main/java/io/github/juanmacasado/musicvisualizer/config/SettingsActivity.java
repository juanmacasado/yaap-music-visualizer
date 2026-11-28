// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.config;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import io.github.juanmacasado.musicvisualizer.core.Options;
import io.github.juanmacasado.musicvisualizer.core.TargetPolicy;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.IntConsumer;

public final class SettingsActivity extends Activity {
    private static final int PRIMARY = 0xfff1f5f4;
    private static final int SECONDARY = 0xffa7b1ae;
    private static final int ACCENT = 0xff83e5cd;
    private static final int BORDER = 0xff2c3232;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Map<String, Integer> pendingSliders = new HashMap<>();
    private final Runnable saveSliders = this::flushSliders;
    private SharedPreferences prefs;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences(ConfigProvider.PREFS, MODE_PRIVATE);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.BLACK);
        scroll.setFillViewport(true);
        scroll.setOnApplyWindowInsetsListener((view, insets) -> {
            Insets safe =
                    insets.getInsets(
                            WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            return insets;
        });
        LinearLayout layout = column();
        layout.setPadding(dp(20), dp(22), dp(20), dp(24));
        layout.setBackgroundColor(Color.BLACK);
        scroll.addView(
                layout,
                new ScrollView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);
        scroll.requestApplyInsets();

        TextView title = text("YAAP Music Visualizer", 27, PRIMARY);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setAccessibilityHeading(true);
        layout.addView(title);
        add(
                layout,
                text("Album artwork and audio visualizer on the lock screen", 14, SECONDARY),
                6);
        if (!TargetPolicy.isSupportedFamily(Build.VERSION.SDK_INT, Build.FINGERPRINT)) {
            add(
                    layout,
                    text("Preview only. This module requires YAAP on OnePlus 12.", 14, ACCENT),
                    10);
        }

        Options options = new Options(prefs.getAll());
        LinearLayout artwork = section(layout, "Album artwork", 24);
        toggle(artwork, "Full-screen album artwork", Options.ART, options.art);
        add(
                artwork,
                text("Hidden when the lock screen hides notifications or media.", 13, SECONDARY),
                2);
        add(artwork, text("Preview", 13, SECONDARY), 6);
        ArtworkPreview preview = new ArtworkPreview(this, options.blur, options.dim);
        preview.setBackground(outline(12, false));
        preview.setClipToOutline(true);
        LinearLayout.LayoutParams previewSize =
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(120));
        previewSize.topMargin = dp(8);
        artwork.addView(preview, previewSize);
        slider(artwork, "Blur", Options.BLUR, options.blur, " %", preview::setBlur);
        slider(artwork, "Dimming", Options.DIM, options.dim, " %", preview::setDim);

        LinearLayout pulse = section(layout, "Pulse", 18);
        toggle(pulse, "Audio visualizer", Options.PULSE, options.pulse);
        toggle(pulse, "Match album colors", Options.ALBUM_COLORS, options.albumColors);
        toggle(
                pulse,
                "Prefer player audio session (experimental)",
                Options.PREFER_PLAYER_SESSION,
                options.preferPlayerSession);
        slider(pulse, "Bars", Options.BARS, options.bars, "", null);
        slider(pulse, "Maximum height", Options.HEIGHT_DP, options.heightDp, " dp", null);
        slider(pulse, "Bottom offset", Options.BOTTOM_DP, options.bottomDp, " dp", null);
        slider(pulse, "Bar spacing", Options.GAP_PERCENT, options.gapPercent, " %", null);
        slider(pulse, "Corner radius", Options.RADIUS_DP, options.radiusDp, " dp", null);
        slider(pulse, "Updates per second", Options.FPS, options.fps, "", null);
        slider(
                pulse,
                "Visual gain",
                Options.GAIN_PERCENT,
                Math.round(options.gain * 100),
                " %",
                null);
        addManualColor(pulse, options.color);

        LinearLayout playback = section(layout, "Playback", 18);
        toggle(playback, "Show only for Poweramp", Options.POWERAMP_ONLY, options.powerampOnly);
        Button stop = button("Disable both effects");
        add(playback, stop, 12);
        stop.setOnClickListener(view -> {
            flushSliders();
            prefs.edit()
                    .putBoolean(Options.ART.key(), false)
                    .putBoolean(Options.PULSE.key(), false)
                    .apply();
            notifySettingsChanged();
            recreate();
        });
        add(
                layout,
                text(
                        "Effects appear when music is playing and the lock screen is awake. Enable"
                                + " the module for SystemUI in Vector.",
                        13,
                        SECONDARY),
                18);
        add(layout, text(versionName() + " · OnePlus 12", 12, SECONDARY), 10);
    }

    private LinearLayout section(LinearLayout parent, String heading, int top) {
        LinearLayout card = column();
        card.setBackground(outline(18, true));
        card.setPadding(dp(16), dp(15), dp(16), dp(15));
        TextView label = text(heading, 18, PRIMARY);
        label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        label.setAccessibilityHeading(true);
        card.addView(label);
        add(parent, card, top);
        return card;
    }

    private void toggle(LinearLayout parent, String title, Options.Flag setting, boolean value) {
        Switch toggle = new Switch(this);
        toggle.setText(title);
        toggle.setTextSize(15);
        toggle.setTextColor(PRIMARY);
        toggle.setMinHeight(dp(48));
        toggle.setSwitchPadding(dp(14));
        toggle.setChecked(value);
        add(parent, toggle, 3);
        toggle.setOnCheckedChangeListener((view, checked) -> {
            prefs.edit().putBoolean(setting.key(), checked).apply();
            notifySettingsChanged();
        });
    }

    private void slider(
            LinearLayout parent,
            String title,
            Options.Range setting,
            int initial,
            String suffix,
            IntConsumer onPreviewChange) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView label = text(title, 15, PRIMARY);
        row.addView(
                label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView readout = text(value(initial, suffix), 15, ACCENT);
        readout.setTypeface(Typeface.MONOSPACE);
        row.addView(readout);
        add(parent, row, 14);

        SeekBar bar = new SeekBar(this);
        bar.setId(View.generateViewId());
        bar.setContentDescription(title);
        bar.setMin(setting.min());
        bar.setMax(setting.max());
        bar.setKeyProgressIncrement(1);
        bar.setProgress(initial);
        bar.setMinimumHeight(dp(48));
        label.setLabelFor(bar.getId());
        readout.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        parent.addView(
                bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));
        bar.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                        readout.setText(value(progress, suffix));
                        if (onPreviewChange != null) onPreviewChange.accept(progress);
                        if (!fromUser) return;
                        pendingSliders.put(setting.key(), progress);
                        main.removeCallbacks(saveSliders);
                        // This also saves changes made by keyboard or accessibility services.
                        main.postDelayed(saveSliders, 180);
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar seekBar) {}

                    @Override
                    public void onStopTrackingTouch(SeekBar seekBar) {
                        flushSliders();
                    }
                });
    }

    private void addManualColor(LinearLayout parent, int currentColor) {
        TextView colorLabel = text("Custom color (#RRGGBB)", 15, PRIMARY);
        add(parent, colorLabel, 12);
        EditText color = new EditText(this);
        color.setId(View.generateViewId());
        color.setSingleLine(true);
        color.setTextColor(PRIMARY);
        color.setText(String.format(Locale.ROOT, "#%06X", currentColor & 0xffffff));
        colorLabel.setLabelFor(color.getId());
        parent.addView(color);
        Button apply = button("Save color");
        add(parent, apply, 6);
        apply.setOnClickListener(view -> {
            try {
                int selectedColor = Color.parseColor(color.getText().toString());
                prefs.edit().putInt(Options.COLOR.key(), selectedColor | 0xff000000).apply();
                notifySettingsChanged();
            } catch (IllegalArgumentException e) {
                color.setError("Use #RRGGBB");
            }
        });
    }

    private void flushSliders() {
        main.removeCallbacks(saveSliders);
        if (pendingSliders.isEmpty()) return;
        SharedPreferences.Editor editor = prefs.edit();
        for (Map.Entry<String, Integer> change : pendingSliders.entrySet()) {
            editor.putInt(change.getKey(), change.getValue());
        }
        pendingSliders.clear();
        editor.apply();
        notifySettingsChanged();
    }

    @Override
    protected void onPause() {
        flushSliders();
        super.onPause();
    }

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (android.content.pm.PackageManager.NameNotFoundException e) {
            return "Unknown version";
        }
    }

    /** Formats a slider value with the user's locale, for example with its own digits. */
    private static String value(int number, String suffix) {
        return String.format(Locale.getDefault(), "%d%s", number, suffix);
    }

    private void notifySettingsChanged() {
        getContentResolver().notifyChange(ConfigProvider.URI, null);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private LinearLayout column() {
        LinearLayout view = new LinearLayout(this);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    private TextView text(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }

    private Button button(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextColor(ACCENT);
        button.setMinHeight(dp(48));
        button.setBackground(outline(12, true));
        return button;
    }

    private GradientDrawable outline(int radius, boolean border) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(Color.BLACK);
        shape.setCornerRadius(dp(radius));
        if (border) shape.setStroke(dp(1), BORDER);
        return shape;
    }

    private void add(LinearLayout parent, View child, int top) {
        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(top);
        parent.addView(child, params);
    }
}
