package com.nnk.chessena.ui.screens.profile;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Observer;
import androidx.lifecycle.Transformations;

import com.nnk.chessena.ChessenaApp;
import com.nnk.chessena.data.ChessRepository;
import com.nnk.chessena.data.local.Session;
import com.nnk.chessena.data.remote.MatchItem;
import com.nnk.chessena.data.remote.UserDto;
import com.nnk.chessena.ui.components.Event;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Dùng chung cho Trang chủ và Hồ sơ: thông tin tài khoản (/api/user/me) + lịch sử đấu. */
public class ProfileViewModel extends AndroidViewModel {

    private final ChessRepository repo;
    private final MutableLiveData<ProfileUiState> state = new MutableLiveData<>(new ProfileUiState());
    /** Kết quả đổi mật khẩu: success + thông báo */
    private final MutableLiveData<Event<PasswordResult>> passwordResult = new MutableLiveData<>();

    public static final class PasswordResult {
        public final boolean success;
        public final String message;

        PasswordResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }
    }
    private final LiveData<Session> sessionLive;
    private final Observer<Session> sessionObserver = this::onSession;

    public ProfileViewModel(@NonNull Application application) {
        super(application);
        ChessenaApp app = (ChessenaApp) application;
        repo = app.getRepository();
        sessionLive = Transformations.distinctUntilChanged(app.getSession().getSession());
        sessionLive.observeForever(sessionObserver);
    }

    public LiveData<ProfileUiState> getState() {
        return state;
    }

    private ProfileUiState current() {
        ProfileUiState s = state.getValue();
        return s != null ? s : new ProfileUiState();
    }

    private void onSession(Session s) {
        if (s.isLoggedIn()) {
            ProfileUiState next = current().copy();
            next.loggedIn = true;
            next.username = s.username;
            state.setValue(next);
            refresh();
        } else {
            state.setValue(new ProfileUiState());
        }
    }

    public void refresh() {
        String username = current().username;
        if (username == null) return;
        ProfileUiState loading = current().copy();
        loading.loading = true;
        loading.error = null;
        state.setValue(loading);

        // Gọi lần lượt /me rồi /history, xong cả hai mới cập nhật giao diện
        repo.me(new ChessRepository.Callback<UserDto>() {
            @Override
            public void onSuccess(UserDto me) {
                loadHistory(username, me, null);
            }

            @Override
            public void onError(String message) {
                loadHistory(username, null, message);
            }
        });
    }

    private void loadHistory(String username, UserDto me, String meError) {
        repo.history(username, new ChessRepository.Callback<List<MatchItem>>() {
            @Override
            public void onSuccess(List<MatchItem> history) {
                finish(me, history, meError);
            }

            @Override
            public void onError(String message) {
                finish(me, null, meError != null ? meError : message);
            }
        });
    }

    private void finish(UserDto me, List<MatchItem> history, String error) {
        ProfileUiState s = current().copy();
        s.loading = false;
        if (me != null) s.user = me;
        if (history != null) s.history = history;
        s.error = error;
        state.setValue(s);
    }

    public LiveData<Event<PasswordResult>> getPasswordResult() {
        return passwordResult;
    }

    /** Kiểm tra dữ liệu đổi mật khẩu, trả về thông báo lỗi hoặc null nếu hợp lệ. */
    public static String validatePasswordChange(String oldPassword, String newPassword, String confirm) {
        if (oldPassword.isEmpty()) return "Vui lòng nhập mật khẩu hiện tại";
        if (newPassword.length() < 6) return "Mật khẩu mới phải có ít nhất 6 ký tự";
        if (newPassword.length() > 72) return "Mật khẩu mới dài tối đa 72 ký tự";
        if (newPassword.equals(oldPassword)) return "Mật khẩu mới phải khác mật khẩu cũ";
        if (!newPassword.equals(confirm)) return "Mật khẩu nhập lại không khớp";
        return null;
    }

    public void changePassword(String oldPassword, String newPassword, String confirm) {
        String err = validatePasswordChange(oldPassword, newPassword, confirm);
        if (err != null) {
            passwordResult.setValue(new Event<>(new PasswordResult(false, err)));
            return;
        }
        repo.changePassword(oldPassword, newPassword, new ChessRepository.Callback<String>() {
            @Override
            public void onSuccess(String message) {
                passwordResult.setValue(new Event<>(new PasswordResult(true, message)));
            }

            @Override
            public void onError(String message) {
                passwordResult.setValue(new Event<>(new PasswordResult(false, message)));
            }
        });
    }

    public void logout() {
        repo.logout();
    }

    @Override
    protected void onCleared() {
        sessionLive.removeObserver(sessionObserver);
    }

    /** 1 = thắng, -1 = thua, 0 = hoà (theo góc nhìn [me]) */
    public static int outcomeFor(MatchItem m, String me) {
        boolean iAmWhite = me != null && me.equalsIgnoreCase(m.playerWhiteUsername);
        String result = m.result != null ? m.result.toUpperCase(Locale.ROOT) : "";
        switch (result) {
            case "WHITE_WIN":
                return iAmWhite ? 1 : -1;
            case "BLACK_WIN":
                return iAmWhite ? -1 : 1;
            default:
                return 0;
        }
    }

    /**
     * Elo của [me] theo thời gian để vẽ biểu đồ: Elo trước ván cũ nhất, rồi Elo sau từng ván.
     * @param historyNewestFirst lịch sử đấu, ván mới nhất đứng đầu (như ChessRepository trả về)
     */
    public static List<Double> eloSeries(List<MatchItem> historyNewestFirst, String me) {
        List<Double> points = new ArrayList<>();
        for (int i = historyNewestFirst.size() - 1; i >= 0; i--) {
            MatchItem m = historyNewestFirst.get(i);
            boolean iAmWhite = me != null && me.equalsIgnoreCase(m.playerWhiteUsername);
            if (points.isEmpty()) points.add(iAmWhite ? m.whiteEloBefore : m.blackEloBefore);
            points.add(iAmWhite ? m.whiteEloAfter : m.blackEloAfter);
        }
        return points;
    }
}
