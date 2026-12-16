package com.nnk.chessena.ui.screens.learn;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.nnk.chessena.ChessenaApp;
import com.nnk.chessena.R;
import com.nnk.chessena.engine.ChessEngine;
import com.nnk.chessena.engine.Square;
import com.nnk.chessena.ui.components.ChessBoardView;
import com.nnk.chessena.ui.components.GameWidgets;
import com.nnk.chessena.ui.theme.AppColors;
import com.nnk.chessena.ui.theme.BoardColors;

import java.util.ArrayList;
import java.util.List;

/** Trang Học cờ: chọn một quân để xem các ô nó có thể đi (dùng chính getMoves của engine). */
public class LearnFragment extends Fragment {

    private static final class Lesson {
        final char piece;
        final String name;
        final String text;

        Lesson(char piece, String name, String text) {
            this.piece = piece;
            this.name = name;
            this.text = text;
        }
    }

    private static final Lesson[] LESSONS = {
            new Lesson('k', "Vua", "Đi 1 ô theo mọi hướng. Có thể nhập thành nếu Vua và Xe chưa di chuyển, giữa chúng không có quân nào và Vua không bị chiếu hay đi qua ô bị tấn công. Vua không bao giờ được đi vào ô bị tấn công."),
            new Lesson('q', "Hậu", "Quân mạnh nhất: đi bao nhiêu ô cũng được theo hàng ngang, dọc và đường chéo."),
            new Lesson('r', "Xe", "Đi thẳng theo hàng ngang hoặc hàng dọc, không giới hạn số ô."),
            new Lesson('b', "Tượng", "Đi chéo không giới hạn số ô, luôn ở trên ô cùng màu."),
            new Lesson('n', "Mã", "Đi hình chữ L (2 ô + 1 ô) và là quân duy nhất nhảy qua được quân khác."),
            new Lesson('p', "Tốt", "Đi thẳng 1 ô (nước đầu được đi 2 ô), ăn chéo 1 ô. Ăn được Tốt vừa đi 2 ô ngay nước kế tiếp (bắt qua đường). Lên tới hàng cuối thì được phong cấp."),
    };

    private static final String[][] RULES = {
            {"Mục tiêu", "Chiếu hết Vua đối phương: Vua bị tấn công (\"Chiếu!\") mà không còn nước nào thoát. Không được đi nước để Vua của mình bị chiếu."},
            {"Hoà cờ", "Hết nước đi mà Vua không bị chiếu (pat), không đủ quân để chiếu hết, 50 nước không ăn quân hay đi Tốt, hoặc lặp lại một thế cờ 3 lần."},
            {"Nhập thành", "Bấm vào Vua rồi chọn ô cách 2 ô về phía Xe. Xe sẽ tự nhảy sang ô bên cạnh Vua."},
            {"Phong cấp", "Khi Tốt đi tới hàng cuối, chọn Hậu, Xe, Tượng hoặc Mã. Máy luôn chọn Hậu."},
            {"Thời gian", "Mỗi bên có đồng hồ riêng; hết giờ là thua."},
    };

    private int selected = 0;
    private final List<View> lessonViews = new ArrayList<>();
    private ChessBoardView board;
    private TextView tvName;
    private TextView tvText;

    public LearnFragment() {
        super(R.layout.fragment_learn);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        if (savedInstanceState != null) selected = savedInstanceState.getInt("selected", 0);

        board = view.findViewById(R.id.board);
        board.setInputEnabled(false);
        tvName = view.findViewById(R.id.tv_lesson_name);
        tvText = view.findViewById(R.id.tv_lesson_text);

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        LinearLayout lessonsRow = view.findViewById(R.id.lessons_row);
        for (int i = 0; i < LESSONS.length; i++) {
            final int index = i;
            View item = inflater.inflate(R.layout.item_lesson, lessonsRow, false);
            ImageView iv = item.findViewById(R.id.iv_piece);
            iv.setImageResource(ChessBoardView.pieceDrawable("w" + LESSONS[i].piece));
            iv.setContentDescription(LESSONS[i].name);
            ((TextView) item.findViewById(R.id.tv_name)).setText(LESSONS[i].name);
            item.setOnClickListener(v -> {
                selected = index;
                renderLesson();
            });
            lessonsRow.addView(item);
            lessonViews.add(item);
        }

        LinearLayout rules = view.findViewById(R.id.rules_container);
        for (String[] rule : RULES) {
            View item = inflater.inflate(R.layout.item_rule, rules, false);
            ((TextView) item.findViewById(R.id.tv_title)).setText(rule[0]);
            ((TextView) item.findViewById(R.id.tv_body)).setText(rule[1]);
            rules.addView(item);
        }

        ChessenaApp.from(requireContext()).getSettings().getSettings().observe(getViewLifecycleOwner(), s -> {
            board.setColors(BoardColors.forTheme(s.boardTheme));
            board.setShowCoordinates(s.showCoordinates);
        });
        renderLesson();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("selected", selected);
    }

    private void renderLesson() {
        Lesson lesson = LESSONS[selected];
        for (int i = 0; i < lessonViews.size(); i++) {
            lessonViews.get(i).setBackground(GameWidgets.roundedWithBorder(requireContext(), AppColors.SURFACE, 10,
                    i == selected ? AppColors.PRIMARY : Color.TRANSPARENT, 2));
        }

        // Thế cờ minh hoạ: một quân Trắng giữa bàn (Tốt ở e2, kèm Mã Đen để minh hoạ nước ăn chéo)
        Square pos = lesson.piece == 'p' ? new Square(6, 4) : new Square(4, 3);
        String[][] rows = new String[8][8];
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                if (r == pos.r && c == pos.c) rows[r][c] = "w" + lesson.piece;
                else if (lesson.piece == 'p' && r == 5 && c == 5) rows[r][c] = "bn";
                else rows[r][c] = ChessEngine.EMPTY;
            }
        }
        ChessEngine e = new ChessEngine();
        e.loadPosition(rows, 'w');

        board.setBoard(rows);
        board.setSelected(pos);
        board.setHints(e.getMoves("w" + lesson.piece, pos.r, pos.c));
        tvName.setText(lesson.name);
        tvText.setText(lesson.text);
    }
}
