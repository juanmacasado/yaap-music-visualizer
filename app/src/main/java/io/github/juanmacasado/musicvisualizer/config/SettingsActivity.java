// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.config;

import android.app.Activity;
import android.app.AlertDialog;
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
import io.github.juanmacasado.musicvisualizer.R;
import io.github.juanmacasado.musicvisualizer.core.Options;
import io.github.juanmacasado.musicvisualizer.core.PulseColorMode;
import io.github.juanmacasado.musicvisualizer.core.PulseStyleId;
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

        TextView title = text(getString(R.string.app_name), 27, PRIMARY);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setAccessibilityHeading(true);
        layout.addView(title);
        add(layout, text(getString(R.string.settings_subtitle), 14, SECONDARY), 6);
        if (!TargetPolicy.isSupportedFamily(Build.VERSION.SDK_INT, Build.FINGERPRINT)) {
            add(layout, text(getString(R.string.unsupported_device), 14, ACCENT), 10);
        }

        Options options = new Options(prefs.getAll());
        LinearLayout artwork = section(layout, getString(R.string.section_artwork), 24);
        toggle(artwork, getString(R.string.artwork_toggle), Options.ART, options.art);
        add(artwork, text(getString(R.string.artwork_privacy_note), 13, SECONDARY), 2);
        add(artwork, text(getString(R.string.preview), 13, SECONDARY), 6);
        ArtworkPreview preview = new ArtworkPreview(this, options.blur, options.dim);
        preview.setBackground(outline(12, false));
        preview.setClipToOutline(true);
        LinearLayout.LayoutParams previewSize =
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(120));
        previewSize.topMargin = dp(8);
        artwork.addView(preview, previewSize);
        slider(
                artwork,
                getString(R.string.blur),
                Options.BLUR,
                options.blur,
                R.string.value_percent,
                preview::setBlur);
        slider(
                artwork,
                getString(R.string.dimming),
                Options.DIM,
                options.dim,
                R.string.value_percent,
                preview::setDim);

        LinearLayout pulse = section(layout, getString(R.string.section_pulse), 18);
        toggle(pulse, getString(R.string.pulse_toggle), Options.PULSE, options.pulse);
        choice(
                pulse,
                getString(R.string.pulse_style),
                Options.STYLE,
                options.style.id,
                new int[] {
                    R.string.style_solid,
                    R.string.style_fading_blocks,
                    R.string.style_neon,
                    R.string.style_meter,
                    R.string.style_minimal_wave,
                    R.string.style_sparkles,
                    R.string.style_matrix,
                    R.string.style_particles,
                    R.string.style_waveform
                });
        choice(
                pulse,
                getString(R.string.pulse_color),
                Options.COLOR_MODE,
                options.colorMode.id,
                new int[] {
                    R.string.color_custom,
                    R.string.color_album,
                    R.string.color_accent,
                    R.string.color_lava_lamp
                });
        choice(
                pulse,
                getString(R.string.bass_haptics),
                Options.HAPTICS,
                options.haptics.id,
                new int[] {
                    R.string.haptics_off,
                    R.string.haptics_with_pulse,
                    R.string.haptics_while_playing
                });
        add(pulse, text(getString(R.string.bass_haptics_note), 13, SECONDARY), 2);
        toggle(
                pulse,
                getString(R.string.prefer_player_session),
                Options.PREFER_PLAYER_SESSION,
                options.preferPlayerSession);
        slider(
                pulse,
                getString(R.string.bars),
                Options.BARS,
                options.bars,
                R.string.value_plain,
                null);
        slider(
                pulse,
                getString(R.string.maximum_height),
                Options.HEIGHT_DP,
                options.heightDp,
                R.string.value_dp,
                null);
        slider(
                pulse,
                getString(R.string.bottom_offset),
                Options.BOTTOM_DP,
                options.bottomDp,
                R.string.value_dp,
                null);
        slider(
                pulse,
                getString(R.string.bar_spacing),
                Options.GAP_PERCENT,
                options.gapPercent,
                R.string.value_percent,
                null);
        slider(
                pulse,
                getString(R.string.corner_radius),
                Options.RADIUS_DP,
                options.radiusDp,
                R.string.value_dp,
                null);
        slider(
                pulse,
                getString(R.string.updates_per_second),
                Options.FPS,
                options.fps,
                R.string.value_plain,
                null);
        slider(
                pulse,
                getString(R.string.visual_gain),
                Options.GAIN_PERCENT,
                Math.round(options.gain * 100),
                R.string.value_percent,
                null);
        addManualColor(pulse, options.color);

        LinearLayout playback = section(layout, getString(R.string.section_playback), 18);
        toggle(
                playback,
                getString(R.string.poweramp_only),
                Options.POWERAMP_ONLY,
                options.powerampOnly);
        Button stop = button(getString(R.string.disable_effects));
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
        add(layout, text(getString(R.string.footer_hint), 13, SECONDARY), 18);
        add(layout, text(getString(R.string.version_line, versionName()), 12, SECONDARY), 10);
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

    /**
     * A row showing the current choice; tapping it opens a single-choice dialog. {@code labels[i]}
     * names the setting value {@code i}, matching the ids of {@link PulseStyleId} and {@link
     * PulseColorMode}.
     */
    private void choice(
            LinearLayout parent, String title, Options.Range setting, int value, int[] labels) {
        LinearLayout row = column();
        row.setMinimumHeight(dp(56));
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setClickable(true);
        row.setFocusable(true);
        row.setBackgroundResource(android.R.drawable.list_selector_background);
        TextView label = text(title, 15, PRIMARY);
        TextView current = text(getString(labels[value]), 14, ACCENT);
        row.addView(label);
        row.addView(current);
        row.setContentDescription(title + ", " + current.getText());
        add(parent, row, 10);
        int[] selected = {value};
        row.setOnClickListener(view -> {
            CharSequence[] items = new CharSequence[labels.length];
            for (int i = 0; i < labels.length; i++) items[i] = getString(labels[i]);
            new AlertDialog.Builder(this)
                    .setTitle(title)
                    .setSingleChoiceItems(
                            items,
                            selected[0],
                            (dialog, which) -> {
                                selected[0] = which;
                                current.setText(items[which]);
                                row.setContentDescription(title + ", " + items[which]);
                                prefs.edit().putInt(setting.key(), which).apply();
                                notifySettingsChanged();
                                dialog.dismiss();
                            })
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
        });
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

    /** {@code format} is a string resource with one {@code %d} for the value. */
    private void slider(
            LinearLayout parent,
            String title,
            Options.Range setting,
            int initial,
            int format,
            IntConsumer onPreviewChange) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView label = text(title, 15, PRIMARY);
        row.addView(
                label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView readout = text(getString(format, initial), 15, ACCENT);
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
                        readout.setText(getString(format, progress));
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
        TextView colorLabel = text(getString(R.string.custom_color), 15, PRIMARY);
        add(parent, colorLabel, 12);
        EditText color = new EditText(this);
        color.setId(View.generateViewId());
        color.setSingleLine(true);
        color.setTextColor(PRIMARY);
        color.setText(String.format(Locale.ROOT, "#%06X", currentColor & 0xffffff));
        colorLabel.setLabelFor(color.getId());
        parent.addView(color);
        Button apply = button(getString(R.string.save_color));
        add(parent, apply, 6);
        apply.setOnClickListener(view -> {
            try {
                int selectedColor = Color.parseColor(color.getText().toString());
                prefs.edit().putInt(Options.COLOR.key(), selectedColor | 0xff000000).apply();
                notifySettingsChanged();
            } catch (IllegalArgumentException e) {
                color.setError(getString(R.string.color_error));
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
            return getString(R.string.unknown_version);
        }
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
