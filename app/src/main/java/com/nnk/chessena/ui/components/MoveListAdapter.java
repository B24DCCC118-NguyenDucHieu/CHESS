package com.nnk.chessena.ui.components;

import android.graphics.Color;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.nnk.chessena.R;
import com.nnk.chessena.engine.MoveRecord;
import com.nnk.chessena.ui.theme.AppColors;

import java.util.ArrayList;
import java.util.List;

/** Danh sách nước đi nằm ngang phía trên bàn cờ: "1. e4  e5  2. Nf3 ...". */
public class MoveListAdapter extends RecyclerView.Adapter<MoveListAdapter.ViewHolder> {

    private List<MoveRecord> moves = new ArrayList<>();

    /** @return true nếu danh sách thay đổi (để màn hình cuộn tới nước mới nhất). */
    public boolean submit(List<MoveRecord> newMoves) {
        if (newMoves.equals(moves)) return false;
        List<MoveRecord> old = moves;
        moves = new ArrayList<>(newMoves);
        int n = old.size();
        int m = moves.size();
        int same = 0; // số nước giống nhau ở đầu danh sách (thường là tất cả trừ nước vừa đi)
        while (same < Math.min(n, m) && old.get(same).equals(moves.get(same))) same++;
        // chỉ vẽ lại phần thay đổi thay vì cả danh sách
        if (same < Math.min(n, m)) notifyItemRangeChanged(same, Math.min(n, m) - same);
        if (m > n) notifyItemRangeInserted(n, m - n);
        else if (m < n) notifyItemRangeRemoved(m, n - m);
        // nước cuối được in đậm: bỏ đậm ở nước cuối cũ, in đậm nước cuối mới
        if (n > 0 && n - 1 < same && n - 1 < m) notifyItemChanged(n - 1);
        if (m > 0 && m - 1 < same) notifyItemChanged(m - 1);
        return true;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_move, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int i) {
        MoveRecord m = moves.get(i);
        boolean last = i == moves.size() - 1;
        if (i % 2 == 0) {
            h.number.setVisibility(View.VISIBLE);
            h.number.setText(h.itemView.getContext().getString(R.string.move_number, i / 2 + 1));
        } else {
            h.number.setVisibility(View.GONE);
        }
        h.notation.setText(m.notation);
        h.notation.setTypeface(null, last ? Typeface.BOLD : Typeface.NORMAL);
        h.notation.setTextColor(last ? Color.WHITE : AppColors.TEXT_SECONDARY);
        if (last) {
            h.notation.setBackground(GameWidgets.rounded(h.itemView.getContext(), AppColors.SURFACE_HIGH, 3));
        } else {
            h.notation.setBackground(null);
        }
    }

    @Override
    public int getItemCount() {
        return moves.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView number;
        final TextView notation;

        ViewHolder(View v) {
            super(v);
            number = v.findViewById(R.id.tv_number);
            notation = v.findViewById(R.id.tv_notation);
        }
    }
}
