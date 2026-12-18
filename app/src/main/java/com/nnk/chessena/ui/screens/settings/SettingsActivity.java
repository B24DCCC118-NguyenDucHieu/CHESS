package com.nnk.chessena.ui.screens.settings;

import com.nnk.chessena.ui.components.Labels;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.nnk.chessena.BuildConfig;
import com.nnk.chessena.ChessenaApp;
import com.nnk.chessena.R;
import com.nnk.chessena.data.local.AppSettings;
import com.nnk.chessena.data.local.BoardTheme;
import com.nnk.chessena.data.local.SettingsStore;
import com.nnk.chessena.ui.components.GameWidgets;
import com.nnk.chessena.ui.navigation.BaseActivity;
import com.nnk.chessena.ui.theme.AppColors;
import com.nnk.chessena.ui.theme.BoardColors;

import java.util.ArrayList;
import java.util.List;

public class SettingsActivity extends BaseActivity {

    /** Callback khi bật/tắt một công tắc */
    private interface Toggle {
        void set(boolean value);
    }

    private SettingsStore store;
    private AppSettings current = new AppSettings();
    private final List<View> themePreviews = new ArrayList<>();
    private MaterialSwitch swSound;
    private MaterialSwitch swCoords;
    private MaterialSwitch swHighlight;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        store = ChessenaApp.from(this).getSettings();

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        LinearLayout themeRow = findViewById(R.id.theme_row);
        for (BoardTheme t : BoardTheme.values()) themeRow.addView(createThemeOption(t));

        swSound = setupToggle(R.id.toggle_sound, getString(R.string.settings_sound), getString(R.string.settings_sound_sub), v -> store.setSound(v));
        swCoords = setupToggle(R.id.toggle_coords, getString(R.string.settings_coords), getString(R.string.settings_coords_sub), v -> store.setCoordinates(v));
        swHighlight = setupToggle(R.id.toggle_highlight, getString(R.string.settings_highlight), getString(R.string.settings_highlight_sub), v -> store.setHighlight(v));

        // Ngôn ngữ: đổi xong AppCompat tự tạo lại các màn đang mở
        ChipGroup languages = findViewById(R.id.chips_language);
        languages.check(ChessenaApp.LANG_EN.equals(ChessenaApp.language()) ? R.id.chip_lang_en : R.id.chip_lang_vi);
        languages.setOnCheckedStateChangeListener((group, ids) -> {
            if (ids.isEmpty()) return;
            String tag = ids.get(0) == R.id.chip_lang_en ? ChessenaApp.LANG_EN : ChessenaApp.LANG_VI;
            if (!tag.equals(ChessenaApp.language())) ChessenaApp.setLanguage(tag);
        });

        ((TextView) findViewById(R.id.tv_api)).setText(getString(R.string.settings_api_url, BuildConfig.API_BASE_URL));
        ((TextView) findViewById(R.id.tv_socket)).setText(getString(R.string.settings_socket_url, BuildConfig.SOCKET_URL));
        ((TextView) findViewById(R.id.tv_version)).setText(getString(R.string.settings_version, BuildConfig.VERSION_NAME));

        store.getSettings().observe(this, s -> {
            current = s;
            render();
        });
    }

    /** Ô xem trước theme: lưới 2x2 màu ô sáng/tối + tên theme. */
    private View createThemeOption(BoardTheme theme) {
        BoardColors c = BoardColors.forTheme(theme);
        int cell = GameWidgets.dp(this, 30);

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginEnd(GameWidgets.dp(this, 10));
        column.setLayoutParams(lp);

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(2);
        int pad = GameWidgets.dp(this, 3);
        grid.setPadding(pad, pad, pad, pad);
        for (int r = 0; r < 2; r++) {
            for (int cc = 0; cc < 2; cc++) {
                View square = new View(this);
                square.setBackgroundColor((r + cc) % 2 == 0 ? c.light : c.dark);
                GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
                glp.width = cell;
                glp.height = cell;
                grid.addView(square, glp);
            }
        }
        grid.setTag(theme);
        themePreviews.add(grid);
        // WRAP_CONTENT: nếu không lưới bị kéo giãn hết cột và viền chọn bị lệch
        column.addView(grid, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        // bấm vào ô màu hay vào tên đều chọn được
        column.setOnClickListener(v -> store.setTheme(theme));
        column.setClickable(true);
        column.setFocusable(true);
        column.setContentDescription(Labels.boardTheme(this, theme));

        TextView label = new TextView(this);
        label.setText(Labels.boardTheme(this, theme));
        label.setTextSize(11);
        label.setTextColor(AppColors.TEXT_SECONDARY);
        label.setMaxLines(2);
        label.setGravity(Gravity.CENTER_HORIZONTAL);
        column.addView(label);
        return column;
    }

    private MaterialSwitch setupToggle(int id, String title, String subtitle, Toggle onChange) {
        View row = findViewById(id);
        ((TextView) row.findViewById(R.id.tv_title)).setText(title);
        ((TextView) row.findViewById(R.id.tv_subtitle)).setText(subtitle);
        MaterialSwitch sw = row.findViewById(R.id.sw);
        sw.setOnCheckedChangeListener((button, checked) -> onChange.set(checked));
        row.setOnClickListener(v -> sw.toggle());
        return sw;
    }

    private void render() {
        for (View preview : themePreviews) {
            boolean selected = preview.getTag() == current.boardTheme;
            preview.setBackground(GameWidgets.roundedWithBorder(this, Color.TRANSPARENT, 6,
                    selected ? AppColors.PRIMARY : Color.TRANSPARENT, 3));
        }
        setChecked(swSound, current.sound);
        setChecked(swCoords, current.showCoordinates);
        setChecked(swHighlight, current.highlightMoves);
    }

    private static void setChecked(MaterialSwitch sw, boolean value) {
        if (sw.isChecked() != value) sw.setChecked(value);
    }
}
