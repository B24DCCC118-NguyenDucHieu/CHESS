package com.nnk.chessena.ui.components;

import android.content.Context;
import android.graphics.Color;
import android.util.AttributeSet;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.nnk.chessena.R;
import com.nnk.chessena.ui.theme.AppColors;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Thanh người chơi: avatar, tên, quân đã ăn được, chênh lệch điểm và đồng hồ. */
public class PlayerBarView extends LinearLayout {

    private final ImageView avatarIcon;
    private final TextView nameView;
    private final TextView subtitleView;
    private final LinearLayout capturedRow;
    private final TextView clockView;

    private List<String> lastCaptured = null;
    private int lastAdvantage = Integer.MIN_VALUE;

    public PlayerBarView(Context context) {
        this(context, null);
    }

    public PlayerBarView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        int h = GameWidgets.dp(context, 8);
        int v = GameWidgets.dp(context, 6);
        setPadding(h, v, h, v);
        inflate(context, R.layout.view_player_bar, this);
        avatarIcon = findViewById(R.id.iv_avatar_icon);
        nameView = findViewById(R.id.tv_name);
        subtitleView = findViewById(R.id.tv_subtitle);
        capturedRow = findViewById(R.id.captured_row);
        clockView = findViewById(R.id.tv_clock);
    }

    /**
     * @param capturedPieces quân đối phương mà người này đã ăn
     * @param clockSeconds   null = không hiện đồng hồ
     * @param advantage      điểm chênh lệch quân so với đối thủ (chỉ hiện khi &gt; 0)
     */
    public void bind(String name, String subtitle, List<String> capturedPieces, Integer clockSeconds,
                     boolean isActive, boolean isBot, int advantage) {
        avatarIcon.setImageResource(isBot ? R.drawable.ic_smart_toy : R.drawable.ic_person);
        nameView.setText(name);
        if (subtitle != null) {
            subtitleView.setVisibility(VISIBLE);
            subtitleView.setText(subtitle);
        } else {
            subtitleView.setVisibility(GONE);
        }
        bindCaptured(capturedPieces, advantage);
        bindClock(clockSeconds, isActive);
    }

    private void bindCaptured(List<String> pieces, int advantage) {
        if (Objects.equals(pieces, lastCaptured) && advantage == lastAdvantage) return;
        lastCaptured = new ArrayList<>(pieces);
        lastAdvantage = advantage;

        String order = "qrbnp";
        List<String> sorted = new ArrayList<>(pieces);
        sorted.sort((a, b) -> Integer.compare(order.indexOf(typeOf(a)), order.indexOf(typeOf(b))));

        capturedRow.removeAllViews();
        int size = GameWidgets.dp(getContext(), 16);
        for (String p : sorted) {
            int res = ChessBoardView.pieceDrawable(p);
            if (res == 0) continue;
            ImageView iv = new ImageView(getContext());
            iv.setImageResource(res);
            capturedRow.addView(iv, new LayoutParams(size, size));
        }
        if (advantage > 0) {
            TextView tv = new TextView(getContext());
            tv.setText(getContext().getString(R.string.material_advantage, advantage));
            tv.setTextColor(AppColors.TEXT_SECONDARY);
            tv.setTextSize(12);
            capturedRow.addView(tv);
        }
    }

    private static char typeOf(String piece) {
        return piece.length() > 1 ? piece.charAt(1) : 'p';
    }

    private void bindClock(Integer seconds, boolean active) {
        if (seconds == null) {
            clockView.setVisibility(GONE);
            return;
        }
        clockView.setVisibility(VISIBLE);
        clockView.setText(GameWidgets.formatClock(seconds));
        boolean low = seconds >= 0 && seconds <= 20;
        int bg;
        int fg;
        if (active && low) {
            bg = AppColors.DANGER;
            fg = Color.WHITE;
        } else if (active) {
            bg = AppColors.CLOCK_ACTIVE;
            fg = AppColors.CLOCK_TEXT_DARK;
        } else {
            bg = AppColors.SURFACE_HIGH;
            fg = AppColors.CLOCK_INACTIVE;
        }
        clockView.setBackground(GameWidgets.rounded(getContext(), bg, 4));
        clockView.setTextColor(fg);
    }
}
