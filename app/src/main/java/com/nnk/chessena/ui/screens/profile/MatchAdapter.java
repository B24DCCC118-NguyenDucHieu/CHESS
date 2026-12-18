package com.nnk.chessena.ui.screens.profile;

import android.content.Context;
import android.widget.Toast;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.nnk.chessena.R;
import com.nnk.chessena.ui.navigation.Navigator;
import com.nnk.chessena.data.remote.MatchItem;
import com.nnk.chessena.ui.theme.AppColors;

import java.util.ArrayList;
import java.util.List;

/** Danh sách lịch sử đấu trong màn Hồ sơ. */
public class MatchAdapter extends RecyclerView.Adapter<MatchAdapter.ViewHolder> {

    private List<MatchItem> items = new ArrayList<>();
    private String me;

    public void submit(List<MatchItem> items, String me) {
        List<MatchItem> old = this.items;
        List<MatchItem> fresh = new ArrayList<>(items);
        boolean sameViewer = me != null ? me.equalsIgnoreCase(this.me) : this.me == null;
        DiffUtil.DiffResult diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override
            public int getOldListSize() {
                return old.size();
            }

            @Override
            public int getNewListSize() {
                return fresh.size();
            }

            @Override
            public boolean areItemsTheSame(int o, int n) {
                return old.get(o).id == fresh.get(n).id;
            }

            @Override
            public boolean areContentsTheSame(int o, int n) {
                // một ván đã lưu thì không đổi nữa; chỉ cần vẽ lại khi đổi người xem
                return sameViewer;
            }
        });
        this.items = fresh;
        this.me = me;
        diff.dispatchUpdatesTo(this);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_match, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        MatchItem m = items.get(position);
        boolean iAmWhite = me != null && me.equalsIgnoreCase(m.playerWhiteUsername);
        String opponent = iAmWhite ? m.playerBlackUsername : m.playerWhiteUsername;
        long before = Math.round(iAmWhite ? m.whiteEloBefore : m.blackEloBefore);
        long after = Math.round(iAmWhite ? m.whiteEloAfter : m.blackEloAfter);
        long delta = after - before;

        String label;
        int color;
        switch (ProfileViewModel.outcomeFor(m, me)) {
            case 1:
                label = h.itemView.getContext().getString(R.string.result_win);
                color = AppColors.PRIMARY;
                break;
            case -1:
                label = h.itemView.getContext().getString(R.string.result_loss);
                color = AppColors.DANGER;
                break;
            default:
                label = h.itemView.getContext().getString(R.string.result_draw);
                color = AppColors.TEXT_SECONDARY;
                break;
        }

        String playedAt = m.playedAt != null ? m.playedAt.replace('T', ' ') : "";
        if (playedAt.length() > 16) playedAt = playedAt.substring(0, 16);

        h.dot.setBackgroundTintList(ColorStateList.valueOf(color));
        Context ctx = h.itemView.getContext();
        h.opponent.setText(ctx.getString(R.string.match_vs, opponent));
        boolean canReplay = m.moves != null && !m.moves.trim().isEmpty();
        String meta = ctx.getString(R.string.match_meta, ctx.getString(iAmWhite ? R.string.color_white : R.string.color_black), playedAt);
        h.meta.setText(canReplay ? ctx.getString(R.string.match_meta_replay, meta) : meta);
        h.itemView.setOnClickListener(v -> {
            if (canReplay) {
                Navigator.openReplay(ctx, m, me);
            } else {
                Toast.makeText(ctx, R.string.replay_unavailable, Toast.LENGTH_SHORT).show();
            }
        });
        h.result.setText(label);
        h.result.setTextColor(color);
        h.elo.setText(ctx.getString(R.string.match_elo_change, String.valueOf(after), (delta >= 0 ? "+" : "") + delta));
        h.elo.setTextColor(delta >= 0 ? AppColors.PRIMARY : AppColors.DANGER);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final View dot;
        final TextView opponent;
        final TextView meta;
        final TextView result;
        final TextView elo;

        ViewHolder(View v) {
            super(v);
            dot = v.findViewById(R.id.dot);
            opponent = v.findViewById(R.id.tv_opponent);
            meta = v.findViewById(R.id.tv_meta);
            result = v.findViewById(R.id.tv_result);
            elo = v.findViewById(R.id.tv_elo);
        }
    }
}
