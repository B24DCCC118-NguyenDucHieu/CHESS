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
        final int name;
        final int text;

        Lesson(char piece, int name, int text) {
            this.piece = piece;
            this.name = name;
            this.text = text;
        }
    }

    private static final Lesson[] LESSONS = {
            new Lesson('k', R.string.piece_king, R.string.learn_king),
            new Lesson('q', R.string.piece_queen, R.string.learn_queen),
            new Lesson('r', R.string.piece_rook, R.string.learn_rook),
            new Lesson('b', R.string.piece_bishop, R.string.learn_bishop),
            new Lesson('n', R.string.piece_knight, R.string.learn_knight),
            new Lesson('p', R.string.piece_pawn, R.string.learn_pawn),
    };

    /** {tiêu đề, nội dung} – id chuỗi */
    private static final int[][] RULES = {
            {R.string.rule_goal_title, R.string.rule_goal},
            {R.string.rule_draw_title, R.string.rule_draw},
            {R.string.rule_castle_title, R.string.rule_castle},
            {R.string.rule_promo_title, R.string.rule_promo},
            {R.string.rule_time_title, R.string.rule_time},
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
            iv.setContentDescription(getString(LESSONS[i].name));
            ((TextView) item.findViewById(R.id.tv_name)).setText(LESSONS[i].name);
            item.setOnClickListener(v -> {
                selected = index;
                renderLesson();
            });
            lessonsRow.addView(item);
            lessonViews.add(item);
        }

        LinearLayout rules = view.findViewById(R.id.rules_container);
        for (int[] rule : RULES) {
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
