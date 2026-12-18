package com.nnk.chessena.ui.screens.profile;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.nnk.chessena.R;
import com.nnk.chessena.data.remote.UserDto;
import com.nnk.chessena.ui.components.EloChartView;
import com.nnk.chessena.ui.components.GameWidgets;
import com.nnk.chessena.ui.navigation.Navigator;
import com.nnk.chessena.ui.theme.AppColors;

public class ProfileFragment extends Fragment {

    private final MatchAdapter adapter = new MatchAdapter();
    private static final int HISTORY_PAGE = 10;
    /** Số ván đang hiện trong lịch sử; bấm "Xem thêm" để tăng */
    private int historyLimit = HISTORY_PAGE;
    private TextView btnMoreHistory;
    private AlertDialog profileDialog;

    public ProfileFragment() {
        super(R.layout.fragment_profile);
    }

    private ProfileViewModel vm;
    private AlertDialog passwordDialog;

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
        view.findViewById(R.id.btn_change_password).setOnClickListener(v -> showChangePasswordDialog());
        view.findViewById(R.id.btn_edit_profile).setOnClickListener(v -> showEditProfileDialog());
        vm.getProfileResult().observe(getViewLifecycleOwner(), event -> {
            ProfileViewModel.PasswordResult r = event.getContentIfNotHandled();
            if (r == null) return;
            if (r.success) {
                if (profileDialog != null) profileDialog.dismiss();
                Toast.makeText(requireContext(), r.message, Toast.LENGTH_SHORT).show();
            } else if (profileDialog != null && profileDialog.isShowing()) {
                TextView err = profileDialog.findViewById(R.id.tv_profile_error);
                if (err != null) {
                    err.setText(r.message);
                    err.setVisibility(View.VISIBLE);
                }
                profileDialog.getButton(DialogInterface.BUTTON_POSITIVE).setEnabled(true);
            }
        });
        vm.getPasswordResult().observe(getViewLifecycleOwner(), event -> {
            ProfileViewModel.PasswordResult r = event.getContentIfNotHandled();
            if (r == null) return;
            if (r.success) {
                if (passwordDialog != null) passwordDialog.dismiss();
                Toast.makeText(requireContext(), r.message, Toast.LENGTH_SHORT).show();
            } else if (passwordDialog != null && passwordDialog.isShowing()) {
                TextView err = passwordDialog.findViewById(R.id.tv_password_error);
                if (err != null) {
                    err.setText(r.message);
                    err.setVisibility(View.VISIBLE);
                }
                passwordDialog.getButton(DialogInterface.BUTTON_POSITIVE).setEnabled(true);
            }
        });

        RecyclerView rv = view.findViewById(R.id.rv_history);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);
        btnMoreHistory = view.findViewById(R.id.btn_more_history);
        btnMoreHistory.setOnClickListener(v -> {
            historyLimit += HISTORY_PAGE * 2;
            ProfileUiState current = vm.getState().getValue();
            if (current != null) renderHistory(current);
        });

        View panelLoggedOut = view.findViewById(R.id.panel_logged_out);
        View panelLoggedIn = view.findViewById(R.id.panel_logged_in);
        TextView tvAvatar = view.findViewById(R.id.tv_avatar);
        TextView tvUsername = view.findViewById(R.id.tv_username);
        TextView tvEmail = view.findViewById(R.id.tv_email);
        TextView tvNationality = view.findViewById(R.id.tv_nationality);
        TextView tvElo = view.findViewById(R.id.tv_elo);
        View progress = view.findViewById(R.id.progress_history);
        View sectionChart = view.findViewById(R.id.section_elo_chart);
        EloChartView eloChart = view.findViewById(R.id.elo_chart);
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
            bindOptional(tvNationality, nationalityLine(s.user));
            tvElo.setText(s.user != null && s.user.elo != null ? String.valueOf(Math.round(s.user.elo)) : "—");

            bindStat(statWins, getString(R.string.stat_wins), s.wins(), AppColors.PRIMARY);
            bindStat(statDraws, getString(R.string.stat_draws), s.draws(), AppColors.TEXT_SECONDARY);
            bindStat(statLosses, getString(R.string.stat_losses), s.losses(), AppColors.DANGER);

            progress.setVisibility(s.loading && s.history.isEmpty() ? View.VISIBLE : View.GONE);
            tvError.setVisibility(s.error != null ? View.VISIBLE : View.GONE);
            tvError.setText(s.error);
            tvEmpty.setVisibility(!s.loading && s.history.isEmpty() && s.error == null ? View.VISIBLE : View.GONE);
            renderHistory(s);
            java.util.List<Double> elo = ProfileViewModel.eloSeries(s.history, s.username);
            sectionChart.setVisibility(elo.size() >= 2 ? View.VISIBLE : View.GONE);
            eloChart.setPoints(elo);
        });
    }

    /** Chỉ đưa [historyLimit] ván gần nhất vào danh sách (nằm trong ScrollView nên không tái sử dụng dòng). */
    private void renderHistory(ProfileUiState s) {
        int total = s.history.size();
        adapter.submit(total > historyLimit ? s.history.subList(0, historyLimit) : s.history, s.username);
        btnMoreHistory.setVisibility(total > historyLimit ? View.VISIBLE : View.GONE);
        btnMoreHistory.setText(getString(R.string.profile_more_history, total - historyLimit));
    }

    /** "Quốc tịch: Việt Nam • Năm sinh: 2004" (bỏ phần nào chưa có) */
    private String nationalityLine(UserDto u) {
        if (u == null) return null;
        StringBuilder sb = new StringBuilder();
        if (u.nationality != null) sb.append(getString(R.string.profile_nationality, u.nationality));
        if (u.birthYear != null) {
            if (sb.length() > 0) sb.append(" • ");
            sb.append(getString(R.string.profile_birth_year, u.birthYear));
        }
        return sb.length() > 0 ? sb.toString() : null;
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

    /** Hộp thoại sửa email / quốc tịch / năm sinh, điền sẵn giá trị hiện tại. */
    private void showEditProfileDialog() {
        ProfileUiState s = vm.getState().getValue();
        UserDto u = s != null ? s.user : null;
        View form = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_edit_profile, null);
        TextView etEmail = form.findViewById(R.id.et_email);
        GameWidgets.latinKeyboard(etEmail);
        TextView etNationality = form.findViewById(R.id.et_nationality);
        TextView etBirthYear = form.findViewById(R.id.et_birth_year);
        TextView tvError = form.findViewById(R.id.tv_profile_error);
        if (u != null) {
            etEmail.setText(u.email != null ? u.email : "");
            etNationality.setText(u.nationality != null ? u.nationality : "");
            etBirthYear.setText(u.birthYear != null ? String.valueOf(u.birthYear) : "");
        }
        profileDialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.action_edit_profile)
                .setView(form)
                .setPositiveButton(R.string.action_save, null) // gán sau để không tự đóng khi có lỗi
                .setNegativeButton(R.string.action_cancel, null)
                .show();
        profileDialog.setOnDismissListener(d -> profileDialog = null);
        profileDialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(v -> {
            tvError.setVisibility(View.GONE);
            v.setEnabled(false);
            vm.updateProfile(etEmail.getText().toString(), etNationality.getText().toString(),
                    etBirthYear.getText().toString());
        });
    }

    private void showChangePasswordDialog() {
        View form = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_change_password, null);
        TextView etOld = form.findViewById(R.id.et_old_password);
        TextView etNew = form.findViewById(R.id.et_new_password);
        TextView etConfirm = form.findViewById(R.id.et_confirm_password);
        GameWidgets.latinKeyboard(etOld, etNew, etConfirm);
        TextView tvError = form.findViewById(R.id.tv_password_error);
        passwordDialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.action_change_password)
                .setView(form)
                .setPositiveButton(R.string.action_save, null) // gán sau để không tự đóng khi có lỗi
                .setNegativeButton(R.string.action_cancel, null)
                .show();
        passwordDialog.setOnDismissListener(d -> passwordDialog = null);
        passwordDialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(v -> {
            tvError.setVisibility(View.GONE);
            v.setEnabled(false); // tránh bấm nhiều lần khi đang gửi
            vm.changePassword(etOld.getText().toString(), etNew.getText().toString(), etConfirm.getText().toString());
        });
    }

    @Override
    public void onDestroyView() {
        if (passwordDialog != null) passwordDialog.dismiss();
        if (profileDialog != null) profileDialog.dismiss();
        super.onDestroyView();
    }
}
