package com.nnk.chessena.ui.screens.profile;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.nnk.chessena.R;
import com.nnk.chessena.ui.components.GameWidgets;
import com.nnk.chessena.ui.navigation.Navigator;
import com.nnk.chessena.ui.theme.AppColors;

public class ProfileFragment extends Fragment {

    private final MatchAdapter adapter = new MatchAdapter();

    public ProfileFragment() {
        super(R.layout.fragment_profile);
    }

    private ProfileViewModel vm;

    /** Mở lại tab Hồ sơ thì tải lại Elo + lịch sử đấu */
    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden && vm != null) vm.refresh();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        // Dùng chung ViewModel với Trang chủ (gắn với MainActivity)
        vm = new ViewModelProvider(requireActivity()).get(ProfileViewModel.class);

        View btnRefresh = view.findViewById(R.id.btn_refresh);
        btnRefresh.setOnClickListener(v -> vm.refresh());
        view.findViewById(R.id.btn_settings).setOnClickListener(v -> Navigator.openSettings(requireContext()));
        view.findViewById(R.id.btn_login).setOnClickListener(v -> Navigator.openLogin(requireContext()));
        view.findViewById(R.id.btn_logout).setOnClickListener(v -> vm.logout());

        RecyclerView rv = view.findViewById(R.id.rv_history);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);

        View panelLoggedOut = view.findViewById(R.id.panel_logged_out);
        View panelLoggedIn = view.findViewById(R.id.panel_logged_in);
        TextView tvAvatar = view.findViewById(R.id.tv_avatar);
        TextView tvUsername = view.findViewById(R.id.tv_username);
        TextView tvEmail = view.findViewById(R.id.tv_email);
        TextView tvNationality = view.findViewById(R.id.tv_nationality);
        TextView tvElo = view.findViewById(R.id.tv_elo);
        View progress = view.findViewById(R.id.progress_history);
        TextView tvError = view.findViewById(R.id.tv_error);
        View tvEmpty = view.findViewById(R.id.tv_empty);
        View statWins = view.findViewById(R.id.stat_wins);
        View statDraws = view.findViewById(R.id.stat_draws);
        View statLosses = view.findViewById(R.id.stat_losses);

        vm.getState().observe(getViewLifecycleOwner(), s -> {
            btnRefresh.setVisibility(s.loggedIn ? View.VISIBLE : View.GONE);
            panelLoggedOut.setVisibility(s.loggedIn ? View.GONE : View.VISIBLE);
            panelLoggedIn.setVisibility(s.loggedIn ? View.VISIBLE : View.GONE);
            if (!s.loggedIn) return;

            GameWidgets.bindAvatar(tvAvatar, s.username != null ? s.username : "?");
            tvUsername.setText(s.username != null ? s.username : "");
            bindOptional(tvEmail, s.user != null ? s.user.email : null);
            bindOptional(tvNationality, s.user != null && s.user.nationality != null
                    ? "Quốc tịch: " + s.user.nationality : null);
            tvElo.setText(s.user != null && s.user.elo != null ? String.valueOf(Math.round(s.user.elo)) : "—");

            bindStat(statWins, "Thắng", s.wins(), AppColors.PRIMARY);
            bindStat(statDraws, "Hoà", s.draws(), AppColors.TEXT_SECONDARY);
            bindStat(statLosses, "Thua", s.losses(), AppColors.DANGER);

            progress.setVisibility(s.loading && s.history.isEmpty() ? View.VISIBLE : View.GONE);
            tvError.setVisibility(s.error != null ? View.VISIBLE : View.GONE);
            tvError.setText(s.error);
            tvEmpty.setVisibility(!s.loading && s.history.isEmpty() && s.error == null ? View.VISIBLE : View.GONE);
            adapter.submit(s.history, s.username);
        });
    }

    private static void bindOptional(TextView tv, String text) {
        tv.setVisibility(text != null ? View.VISIBLE : View.GONE);
        tv.setText(text);
    }

    private static void bindStat(View root, String label, int value, int color) {
        TextView tvValue = root.findViewById(R.id.tv_value);
        tvValue.setText(String.valueOf(value));
        tvValue.setTextColor(color);
        tvValue.setTextSize(22);
        TextView tvLabel = root.findViewById(R.id.tv_label);
        tvLabel.setText(label);
        tvLabel.setTextSize(13);
    }
}
