package com.nnk.chessena.ui.screens.ranking;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.nnk.chessena.ChessenaApp;
import com.nnk.chessena.R;
import com.nnk.chessena.data.local.Session;
import com.nnk.chessena.data.remote.RankingItem;
import com.nnk.chessena.ui.components.GameWidgets;
import com.nnk.chessena.ui.navigation.Navigator;
import com.nnk.chessena.ui.theme.AppColors;

import java.util.ArrayList;
import java.util.List;

public class RankingFragment extends Fragment {

    private final RankingAdapter adapter = new RankingAdapter();
    private String myUsername = null;
    private RankingUiState state = RankingUiState.initial();
    private RankingViewModel vm;
    private boolean sessionSeen = false;

    private View panelLogin;
    private View panelLoading;
    private View panelError;
    private TextView tvError;
    private RecyclerView rv;

    public RankingFragment() {
        super(R.layout.fragment_ranking);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        vm = new ViewModelProvider(this).get(RankingViewModel.class);

        panelLogin = view.findViewById(R.id.panel_login);
        panelLoading = view.findViewById(R.id.panel_loading);
        panelError = view.findViewById(R.id.panel_error);
        tvError = view.findViewById(R.id.tv_error);
        rv = view.findViewById(R.id.rv_ranking);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);

        view.findViewById(R.id.btn_login).setOnClickListener(v -> Navigator.openLogin(requireContext()));
        view.findViewById(R.id.btn_retry).setOnClickListener(v -> vm.load());

        ChessenaApp.from(requireContext()).getSession().getSession().observe(getViewLifecycleOwner(), (Session s) -> {
            // vừa đăng nhập (không tính lần nhận phiên đầu tiên, lúc đó ViewModel đã tự tải)
            boolean justLoggedIn = sessionSeen && myUsername == null && s.username != null;
            sessionSeen = true;
            myUsername = s.username;
            if (justLoggedIn) vm.load();
            render();
        });
        vm.getState().observe(getViewLifecycleOwner(), s -> {
            state = s;
            render();
        });
    }

    /** Mở lại tab Xếp hạng thì tải bảng mới (Elo có thể vừa thay đổi) */
    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden && vm != null && myUsername != null) vm.load();
    }

    private void render() {
        boolean loggedOut = myUsername == null;
        panelLogin.setVisibility(loggedOut ? View.VISIBLE : View.GONE);
        panelLoading.setVisibility(!loggedOut && state.loading ? View.VISIBLE : View.GONE);
        boolean showError = !loggedOut && !state.loading && state.error != null;
        panelError.setVisibility(showError ? View.VISIBLE : View.GONE);
        tvError.setText(state.error);
        boolean showList = !loggedOut && !state.loading && state.error == null;
        rv.setVisibility(showList ? View.VISIBLE : View.GONE);
        if (showList) adapter.submit(state.items, myUsername);
    }

    /** Một dòng trong bảng xếp hạng: huy chương/thứ hạng, avatar, tên, Elo. */
    static class RankingAdapter extends RecyclerView.Adapter<RankingAdapter.ViewHolder> {
        private static final int[] MEDALS = {0xFFFFD700, 0xFFC0C0C0, 0xFFCD7F32};

        private List<RankingItem> items = new ArrayList<>();
        private String me;

        void submit(List<RankingItem> items, String me) {
            List<RankingItem> old = this.items;
            List<RankingItem> fresh = new ArrayList<>(items);
            String oldMe = this.me;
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
                    RankingItem a = old.get(o);
                    RankingItem b = fresh.get(n);
                    // vị trí quyết định huy chương / số thứ hạng nên đổi chỗ cũng phải vẽ lại
                    return o == n && Math.round(a.elo) == Math.round(b.elo)
                            && isMe(a, oldMe) == isMe(b, me);
                }
            });
            this.items = fresh;
            this.me = me;
            diff.dispatchUpdatesTo(this);
        }

        private static boolean isMe(RankingItem item, String me) {
            return item.username != null && item.username.equalsIgnoreCase(me);
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_ranking, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder h, int i) {
            RankingItem item = items.get(i);
            boolean isMe = item.username != null && item.username.equalsIgnoreCase(me);
            h.itemView.setBackground(GameWidgets.rounded(h.itemView.getContext(),
                    isMe ? AppColors.PRIMARY_DARK : AppColors.SURFACE, 10));
            if (i < 3) {
                h.medal.setVisibility(View.VISIBLE);
                h.medal.setImageTintList(ColorStateList.valueOf(MEDALS[i]));
                h.rank.setVisibility(View.GONE);
            } else {
                h.medal.setVisibility(View.GONE);
                h.rank.setVisibility(View.VISIBLE);
                h.rank.setText(h.itemView.getContext().getString(R.string.rank_number, i + 1));
            }
            GameWidgets.bindAvatar(h.avatar, item.username);
            h.name.setText(isMe ? h.itemView.getContext().getString(R.string.rank_me, item.username) : item.username);
            h.elo.setText(String.valueOf(Math.round(item.elo)));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            final ImageView medal;
            final TextView rank;
            final TextView avatar;
            final TextView name;
            final TextView elo;

            ViewHolder(View v) {
                super(v);
                medal = v.findViewById(R.id.iv_medal);
                rank = v.findViewById(R.id.tv_rank);
                avatar = v.findViewById(R.id.tv_avatar);
                name = v.findViewById(R.id.tv_name);
                elo = v.findViewById(R.id.tv_elo);
            }
        }
    }
}
