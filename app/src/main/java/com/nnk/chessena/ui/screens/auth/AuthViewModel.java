package com.nnk.chessena.ui.screens.auth;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.nnk.chessena.ChessenaApp;
import com.nnk.chessena.data.ChessRepository;
import com.nnk.chessena.data.remote.RegisterRequest;
import com.nnk.chessena.data.remote.UserDto;

import java.util.regex.Pattern;

public class AuthViewModel extends AndroidViewModel {

    /** Giống quy tắc của server (RegisterRequest): 3–20 ký tự, chữ không dấu, số, _ hoặc . */
    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9_.]{3,20}$");
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");

    private final ChessRepository repo;
    private final MutableLiveData<AuthUiState> state = new MutableLiveData<>(new AuthUiState());

    public AuthViewModel(@NonNull Application application) {
        super(application);
        repo = ((ChessenaApp) application).getRepository();
    }

    public LiveData<AuthUiState> getState() {
        return state;
    }

    public void login(String username, String password) {
        if (username.trim().isEmpty() || password.trim().isEmpty()) {
            state.setValue(AuthUiState.error("Vui lòng nhập tên đăng nhập và mật khẩu"));
            return;
        }
        state.setValue(AuthUiState.loading());
        repo.login(username, password, new ChessRepository.Callback<UserDto>() {
            @Override
            public void onSuccess(UserDto data) {
                state.setValue(AuthUiState.success(null));
            }

            @Override
            public void onError(String message) {
                state.setValue(AuthUiState.error(message));
            }
        });
    }

    public void register(String username, String email, String password, String confirm,
                         String nationality, String birthYear) {
        String err = validate(username, email, password, confirm, birthYear);
        if (err != null) {
            state.setValue(AuthUiState.error(err));
            return;
        }
        state.setValue(AuthUiState.loading());
        String nat = nationality.trim();
        RegisterRequest req = new RegisterRequest(
                username.trim(),
                email.trim(),
                password,
                nat.isEmpty() ? null : nat,
                parseIntOrNull(birthYear.trim())
        );
        repo.register(req, new ChessRepository.Callback<UserDto>() {
            @Override
            public void onSuccess(UserDto data) {
                state.setValue(AuthUiState.success("Đăng ký thành công! Chào mừng " + data.username + "."));
            }

            @Override
            public void onError(String message) {
                state.setValue(AuthUiState.error(message));
            }
        });
    }

    public void clearError() {
        AuthUiState s = state.getValue();
        if (s == null || s.error == null) return;
        state.setValue(new AuthUiState(s.loading, null, s.success, s.info));
    }

    /** Kiểm tra dữ liệu đăng ký, trả về thông báo lỗi hoặc null nếu hợp lệ. */
    public static String validate(String username, String email, String password, String confirm, String birthYear) {
        if (username.trim().length() < 3) return "Tên đăng nhập phải có ít nhất 3 ký tự";
        if (!USERNAME.matcher(username.trim()).matches())
            return "Tên đăng nhập dài tối đa 20 ký tự, chỉ gồm chữ không dấu, số, dấu _ hoặc .";
        if (!EMAIL.matcher(email.trim()).matches()) return "Email không hợp lệ";
        if (password.length() < 6) return "Mật khẩu phải có ít nhất 6 ký tự";
        if (password.length() > 72) return "Mật khẩu dài tối đa 72 ký tự";
        if (!password.equals(confirm)) return "Mật khẩu nhập lại không khớp";
        if (!birthYear.trim().isEmpty()) {
            Integer year = parseIntOrNull(birthYear);
            int y = year != null ? year : 0;
            if (y < 1900 || y > java.util.Calendar.getInstance().get(java.util.Calendar.YEAR))
                return "Năm sinh không hợp lệ";
        }
        return null;
    }

    private static Integer parseIntOrNull(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
