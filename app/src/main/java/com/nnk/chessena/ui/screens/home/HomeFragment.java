package com.nnk.chessena.ui.screens.home;

import com.nnk.chessena.ui.components.Labels;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.nnk.chessena.MainActivity;
import com.nnk.chessena.R;
import com.nnk.chessena.data.local.SavedGameStore;
import com.nnk.chessena.engine.Difficulty;
import com.nnk.chessena.ui.components.GameWidgets;
import com.nnk.chessena.ui.navigation.Navigator;
import com.nnk.chessena.ui.screens.play.GameMode;
import com.nnk.chessena.ui.screens.profile.ProfileUiState;
import com.nnk.chessena.ui.screens.profile.ProfileViewModel;

public class HomeFragment extends Fragment {

    private View btnLogin;
    private View userChip;
    private TextView tvUsername;
    private TextView tvElo;
    private TextView tvAvatar;
    private TextView tvOnlineSubtitle;
    private View statsSection;
    private View statPlayed;
    private View statWins;
    private View statRate;
    private View tileResume;

    public HomeFragment() {
        super(R.layout.fragment_home);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        ProfileViewModel vm = new ViewModelProvider(requireActivity()).get(ProfileViewModel.class);

        btnLogin = view.findViewById(R.id.btn_login);
        userChip = view.findViewById(R.id.user_chip);
        tvUsername = view.findViewById(R.id.tv_username);
        tvElo = view.findViewById(R.id.tv_elo);
        tvAvatar = view.findViewById(R.id.tv_avatar);
        tvOnlineSubtitle = view.findViewById(R.id.tv_online_subtitle);
        statsSection = view.findViewById(R.id.stats_section);
        statPlayed = view.findViewById(R.id.stat_played);
        statWins = view.findViewById(R.id.stat_wins);
        statRate = view.findViewById(R.id.stat_rate);

        btnLogin.setOnClickListener(v -> Navigator.openLogin(requireContext()));
        userChip.setOnClickListener(v -> selectTab(R.id.nav_profile));
        view.findViewById(R.id.card_online).setOnClickListener(v -> Navigator.openPlayOnline(requireContext()));

        tileResume = view.findViewById(R.id.tile_resume);
        setupTile(tileResume, R.drawable.ic_play_arrow, getString(R.string.home_resume_title), "",
                () -> Navigator.openSavedGame(requireContext()));

        setupTile(view.findViewById(R.id.tile_bot), R.drawable.ic_smart_toy, getString(R.string.mode_ai), getString(R.string.home_bot_subtitle),
                () -> Navigator.openSetup(requireContext(), GameMode.AI));
        setupTile(view.findViewById(R.id.tile_local), R.drawable.ic_groups, getString(R.string.mode_local), getString(R.string.home_local_subtitle),
                () -> Navigator.openSetup(requireContext(), GameMode.LOCAL));
        setupTile(view.findViewById(R.id.tile_puzzle), R.drawable.ic_extension, getString(R.string.home_puzzle_title), getString(R.string.home_puzzle_subtitle),
                () -> selectTab(R.id.nav_puzzles));
        setupTile(view.findViewById(R.id.tile_learn), R.drawable.ic_school, getString(R.string.home_learn_title), getString(R.string.home_learn_subtitle),
                () -> selectTab(R.id.nav_learn));

        vm.getState().observe(getViewLifecycleOwner(), this::render);
    }

    @Override
    public void onResume() {
        super.onResume();
        renderSavedGame(); // vừa chơi xong / thoát giữa ván thì cập nhật lại thẻ "Tiếp tục"
    }

    private void renderSavedGame() {
        SavedGameStore.SavedGame g = new SavedGameStore(requireContext()).load();
        tileResume.setVisibility(g != null ? View.VISIBLE : View.GONE);
        if (g == null) return;
        String what;
        if ("LOCAL".equals(g.mode)) {
            what = getString(R.string.home_resume_local);
        } else {
            String level;
            try {
                level = Labels.difficulty(requireContext(), Difficulty.valueOf(g.difficulty));
            } catch (IllegalArgumentException e) {
                level = "?";
            }
            what = getString(R.string.home_resume_ai, level);
        }
        ((TextView) tileResume.findViewById(R.id.tv_subtitle))
                .setText(getResources().getQuantityString(R.plurals.home_resume_subtitle, g.moveCount(), what, g.moveCount()));
    }

    private void selectTab(int id) {
        ((MainActivity) requireActivity()).selectTab(id);
    }

    private void setupTile(View tile, int icon, String title, String subtitle, Runnable onClick) {
        ((ImageView) tile.findViewById(R.id.iv_icon)).setImageResource(icon);
        ((TextView) tile.findViewById(R.id.tv_title)).setText(title);
        ((TextView) tile.findViewById(R.id.tv_subtitle)).setText(subtitle);
        tile.setOnClickListener(v -> onClick.run());
    }

    private void render(ProfileUiState s) {
        btnLogin.setVisibility(s.loggedIn ? View.GONE : View.VISIBLE);
        userChip.setVisibility(s.loggedIn ? View.VISIBLE : View.GONE);
        if (s.loggedIn) {
            tvUsername.setText(s.username != null ? s.username : "");
            tvElo.setText(getString(R.string.elo_value, s.user != null && s.user.elo != null ? String.valueOf(Math.round(s.user.elo)) : "—"));
            GameWidgets.bindAvatar(tvAvatar, s.username != null ? s.username : "?");
        }
        tvOnlineSubtitle.setText(s.loggedIn
                ? getString(R.string.home_online_subtitle)
                : getString(R.string.home_online_login));

        boolean showStats = s.loggedIn && !s.history.isEmpty();
        statsSection.setVisibility(showStats ? View.VISIBLE : View.GONE);
        if (showStats) {
            bindStat(statPlayed, getString(R.string.stat_played), String.valueOf(s.history.size()));
            bindStat(statWins, getString(R.string.stat_wins), String.valueOf(s.wins()));
            bindStat(statRate, getString(R.string.stat_win_rate), (s.wins() * 100 / s.history.size()) + "%");
        }
    }

    private static void bindStat(View root, String label, String value) {
        ((TextView) root.findViewById(R.id.tv_value)).setText(value);
        ((TextView) root.findViewById(R.id.tv_label)).setText(label);
    }
}
