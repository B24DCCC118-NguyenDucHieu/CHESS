package com.nnk.chessena.ui.components;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.nnk.chessena.R;
import com.nnk.chessena.data.local.BoardTheme;
import com.nnk.chessena.engine.ChessEngine;
import com.nnk.chessena.engine.Move;
import com.nnk.chessena.engine.Square;
import com.nnk.chessena.ui.theme.BoardColors;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Bàn cờ vẽ bằng Canvas.
 * flipped = true khi người chơi cầm quân Đen (Đen ở phía dưới).
 */
public class ChessBoardView extends View {

    public interface OnSquareClickListener {
        void onSquareClick(Square square);
    }

    /** Ảnh quân cờ (wp.png, bk.png...). */
    private static final String[] PIECE_KEYS = {
            "wp", "wr", "wn", "wb", "wq", "wk",
            "bp", "br", "bn", "bb", "bq", "bk",
    };
    private static final int[] PIECE_IDS = {
            R.drawable.piece_wp, R.drawable.piece_wr, R.drawable.piece_wn,
            R.drawable.piece_wb, R.drawable.piece_wq, R.drawable.piece_wk,
            R.drawable.piece_bp, R.drawable.piece_br, R.drawable.piece_bn,
            R.drawable.piece_bb, R.drawable.piece_bq, R.drawable.piece_bk,
    };

    /** Id ảnh của quân (vd "wq"), 0 nếu không có. */
    public static int pieceDrawable(String piece) {
        for (int i = 0; i < PIECE_KEYS.length; i++) {
            if (PIECE_KEYS[i].equals(piece)) return PIECE_IDS[i];
        }
        return 0;
    }

    private final Map<String, Bitmap> images = new HashMap<>();
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    // vầng đỏ ô Vua bị chiếu: tạo lại chỉ khi kích thước ô đổi, vị trí đặt bằng Matrix (không cấp phát trong onDraw)
    private RadialGradient checkShader;
    private float checkShaderSize = -1;
    private final Matrix checkMatrix = new Matrix();
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    private String[][] board = new String[0][];
    private BoardColors colors = BoardColors.forTheme(BoardTheme.GREEN);
    private boolean flipped = false;
    private Square selected = null;
    private List<Square> hints = Collections.emptyList();
    private Move lastMove = null;
    private Square checkSquare = null;
    private boolean showCoordinates = true;
    private boolean inputEnabled = true;
    private OnSquareClickListener listener;

    public ChessBoardView(Context context) {
        this(context, null);
    }

    public ChessBoardView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        for (int i = 0; i < PIECE_KEYS.length; i++) {
            images.put(PIECE_KEYS[i], BitmapFactory.decodeResource(getResources(), PIECE_IDS[i]));
        }
        textPaint.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 10,
                getResources().getDisplayMetrics()));
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        strokePaint.setStyle(Paint.Style.STROKE);
        setClickable(true);
    }

    // ------------------------------ Setter ------------------------------

    public void setBoard(String[][] board) {
        this.board = board != null ? board : new String[0][];
        invalidate();
    }

    public void setColors(BoardColors colors) {
        this.colors = colors;
        invalidate();
    }

    public void setFlipped(boolean flipped) {
        this.flipped = flipped;
        invalidate();
    }

    public void setSelected(Square selected) {
        this.selected = selected;
        invalidate();
    }

    public void setHints(List<Square> hints) {
        this.hints = hints != null ? hints : Collections.emptyList();
        invalidate();
    }

    public void setLastMove(Move lastMove) {
        this.lastMove = lastMove;
        invalidate();
    }

    public void setCheckSquare(Square checkSquare) {
        this.checkSquare = checkSquare;
        invalidate();
    }

    public void setShowCoordinates(boolean show) {
        this.showCoordinates = show;
        invalidate();
    }

    public void setInputEnabled(boolean enabled) {
        this.inputEnabled = enabled;
    }

    public void setOnSquareClickListener(OnSquareClickListener listener) {
        this.listener = listener;
    }

    // ------------------------------ Kích thước ------------------------------

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        // Bàn cờ luôn vuông, rộng hết chiều ngang
        int w = MeasureSpec.getSize(widthMeasureSpec);
        setMeasuredDimension(w, w);
    }

    private float cell() {
        return getWidth() / 8f;
    }

    private float left(int c) {
        return (flipped ? 7 - c : c) * cell();
    }

    private float top(int r) {
        return (flipped ? 7 - r : r) * cell();
    }

    private String pieceAt(int r, int c) {
        if (r < 0 || r >= board.length || board[r] == null || c < 0 || c >= board[r].length) return ChessEngine.EMPTY;
        return board[r][c];
    }

    private void fillCell(Canvas canvas, int r, int c, int color) {
        float sq = cell();
        fillPaint.setShader(null);
        fillPaint.setColor(color);
        canvas.drawRect(left(c), top(r), left(c) + sq, top(r) + sq, fillPaint);
    }

    // ------------------------------ Vẽ ------------------------------

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        float sq = cell();

        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                boolean light = (r + c) % 2 == 0;
                fillCell(canvas, r, c, light ? colors.light : colors.dark);
            }
        }
        if (lastMove != null) {
            fillCell(canvas, lastMove.from.r, lastMove.from.c, colors.lastMove);
            fillCell(canvas, lastMove.to.r, lastMove.to.c, colors.lastMove);
        }
        if (selected != null) fillCell(canvas, selected.r, selected.c, colors.selected);
        if (checkSquare != null) {
            float l = left(checkSquare.c);
            float t = top(checkSquare.r);
            if (checkShader == null || checkShaderSize != sq) {
                checkShader = new RadialGradient(0, 0, sq * 0.7f, 0xFFFF2A2A, 0x00FF2A2A, Shader.TileMode.CLAMP);
                checkShaderSize = sq;
            }
            checkMatrix.setTranslate(l + sq / 2, t + sq / 2);
            checkShader.setLocalMatrix(checkMatrix);
            fillPaint.setShader(checkShader);
            canvas.drawRect(l, t, l + sq, t + sq, fillPaint);
            fillPaint.setShader(null);
        }

        if (showCoordinates) {
            Paint.FontMetrics fm = textPaint.getFontMetrics();
            for (int i = 0; i < 8; i++) {
                // số hàng ở cột trái, chữ cột ở hàng dưới (theo góc nhìn người chơi)
                int r = flipped ? 7 - i : i;
                int leftCol = flipped ? 7 : 0;
                textPaint.setColor((r + leftCol) % 2 == 0 ? colors.dark : colors.light);
                canvas.drawText(String.valueOf(8 - r), left(leftCol) + 3f, top(r) + 2f - fm.ascent, textPaint);

                int c = flipped ? 7 - i : i;
                int bottomRow = flipped ? 0 : 7;
                String file = String.valueOf("abcdefgh".charAt(c));
                float tw = textPaint.measureText(file);
                textPaint.setColor((bottomRow + c) % 2 == 0 ? colors.dark : colors.light);
                canvas.drawText(file, left(c) + sq - tw - 3f, top(bottomRow) + sq - 1f - fm.descent, textPaint);
            }
        }

        float pad = sq * 0.04f;
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                String p = pieceAt(r, c);
                if (p.equals(ChessEngine.EMPTY)) continue;
                Bitmap img = images.get(p);
                if (img == null) continue;
                rect.set(left(c) + pad, top(r) + pad, left(c) + sq - pad, top(r) + sq - pad);
                canvas.drawBitmap(img, null, rect, bitmapPaint);
            }
        }

        for (Square h : hints) {
            float cx = left(h.c) + sq / 2;
            float cy = top(h.r) + sq / 2;
            if (pieceAt(h.r, h.c).equals(ChessEngine.EMPTY)) {
                fillPaint.setColor(colors.hint);
                canvas.drawCircle(cx, cy, sq * 0.16f, fillPaint);
            } else {
                strokePaint.setColor(colors.hint);
                strokePaint.setStrokeWidth(sq * 0.08f);
                canvas.drawCircle(cx, cy, sq * 0.46f, strokePaint);
            }
        }
    }

    // ------------------------------ Chạm ------------------------------

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!inputEnabled) return false;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                return true;
            case MotionEvent.ACTION_UP: {
                performClick();
                float sq = cell();
                int vc = Math.max(0, Math.min(7, (int) (event.getX() / sq)));
                int vr = Math.max(0, Math.min(7, (int) (event.getY() / sq)));
                int r = flipped ? 7 - vr : vr;
                int c = flipped ? 7 - vc : vc;
                if (listener != null) listener.onSquareClick(new Square(r, c));
                return true;
            }
            default:
                return super.onTouchEvent(event);
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
