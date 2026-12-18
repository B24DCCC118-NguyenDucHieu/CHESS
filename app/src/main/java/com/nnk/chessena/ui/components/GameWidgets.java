package com.nnk.chessena.ui.components;

import com.nnk.chessena.R;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.nnk.chessena.ui.theme.AppColors;

import java.util.List;
import java.util.Locale;

/** Các hàm dùng chung cho màn hình chơi cờ: tính điểm quân, đồng hồ, hộp thoại, avatar. */
public final class GameWidgets {

    private GameWidgets() {
    }

    public interface PieceCallback {
        void onPick(char piece);
    }

    /** Tổng giá trị quân (Hậu 9, Xe 5, Tượng/Mã 3, Tốt 1). */
    public static int materialValue(List<String> pieces) {
        int sum = 0;
        for (String p : pieces) sum += pieceValue(p);
        return sum;
    }

    private static int pieceValue(String piece) {
        if (piece == null || piece.length() < 2) return 0;
        switch (piece.charAt(1)) {
            case 'q': return 9;
            case 'r': return 5;
            case 'b':
            case 'n': return 3;
            case 'p': return 1;
            default: return 0;
        }
    }

    public static String formatClock(int seconds) {
        int s = Math.max(0, seconds);
        return String.format(Locale.US, "%d:%02d", s / 60, s % 60);
    }

    public static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    /** Nền bo góc với màu tuỳ ý (dùng khi màu thay đổi theo trạng thái). */
    public static GradientDrawable rounded(Context context, int color, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(context, radiusDp));
        return d;
    }

    /** Nền bo góc có viền (dùng cho ô được chọn). */
    public static GradientDrawable roundedWithBorder(Context context, int color, float radiusDp, int borderColor, float borderDp) {
        GradientDrawable d = rounded(context, color, radiusDp);
        d.setStroke(dp(context, borderDp), borderColor);
        return d;
    }

    /** Avatar: chữ cái đầu của tên, viết hoa. */
    public static void bindAvatar(TextView avatar, String name) {
        avatar.setText(name == null || name.isEmpty() ? "" : name.substring(0, 1).toUpperCase(Locale.ROOT));
    }

    // ------------------------------ Hộp thoại ------------------------------

    public static AlertDialog showPromotionDialog(Context context, char color, PieceCallback onPick) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        int pad = dp(context, 16);
        row.setPadding(pad, dp(context, 8), pad, 0);

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(context.getString(R.string.promotion_title))
                .setView(row)
                .setCancelable(false)
                .create();

        for (char t : new char[]{'q', 'r', 'b', 'n'}) {
            final char piece = t;
            ImageView iv = new ImageView(context);
            iv.setImageResource(ChessBoardView.pieceDrawable("" + color + t));
            iv.setBackground(rounded(context, AppColors.SURFACE_HIGH, 8));
            int p = dp(context, 4);
            iv.setPadding(p, p, p, p);
            iv.setOnClickListener(v -> {
                dialog.dismiss();
                onPick.onPick(piece);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(context, 60), dp(context, 60));
            int m = dp(context, 5);
            lp.setMargins(m, 0, m, 0);
            row.addView(iv, lp);
        }
        dialog.show();
        return dialog;
    }

    /** Hộp thoại kết thúc ván: nút chơi lại (nếu có) + nút context.getString(R.string.action_exit). */
    public static AlertDialog showGameOverDialog(Context context, String title, String message,
                                                 String rematchLabel, Runnable onRematch, Runnable onExit) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setMessage(message)
                .setCancelable(false)
                .setNegativeButton(context.getString(R.string.action_exit), (d, w) -> onExit.run());
        if (onRematch != null) builder.setPositiveButton(rematchLabel, (d, w) -> onRematch.run());
        AlertDialog dialog = builder.show();
        dialog.getButton(DialogInterface.BUTTON_NEGATIVE).setTextColor(AppColors.TEXT_SECONDARY);
        return dialog;
    }

    /** Như trên, thêm một nút ở giữa (vd "Phân tích"). */
    public static AlertDialog showGameOverDialog(Context context, String title, String message,
                                                 String rematchLabel, Runnable onRematch, Runnable onExit,
                                                 String extraLabel, Runnable onExtra) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setMessage(message)
                .setCancelable(false)
                .setNegativeButton(context.getString(R.string.action_exit), (d, w) -> onExit.run())
                .setNeutralButton(extraLabel, (d, w) -> onExtra.run());
        if (onRematch != null) builder.setPositiveButton(rematchLabel, (d, w) -> onRematch.run());
        AlertDialog dialog = builder.show();
        dialog.getButton(DialogInterface.BUTTON_NEGATIVE).setTextColor(AppColors.TEXT_SECONDARY);
        return dialog;
    }

    /** Hộp thoại xác nhận (đầu hàng, rời trận...). */
    public static AlertDialog showConfirmDialog(Context context, String title, String message,
                                                String confirm, Runnable onConfirm) {
        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(confirm, (d, w) -> onConfirm.run())
                .setNegativeButton(R.string.action_cancel, null)
                .show();
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setTextColor(AppColors.DANGER);
        return dialog;
    }

    /**
     * Ô chỉ nhận chữ không dấu (tên đăng nhập, mật khẩu, email): gợi ý bàn phím tiếng Anh,
     * nếu không khi app ở tiếng Việt bàn phím Telex sẽ biến "tester" thành "tểt".
     */
    public static void latinKeyboard(android.widget.TextView... fields) {
        for (android.widget.TextView f : fields) f.setImeHintLocales(new android.os.LocaleList(java.util.Locale.US));
    }
}
