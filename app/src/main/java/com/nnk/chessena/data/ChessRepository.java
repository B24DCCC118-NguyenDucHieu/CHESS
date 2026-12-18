package com.nnk.chessena.data;

import com.nnk.chessena.R;
import com.nnk.chessena.ChessenaApp;
import android.content.Context;

import com.nnk.chessena.data.local.SessionStore;
import com.nnk.chessena.data.remote.ApiService;
import com.nnk.chessena.data.remote.ChangePasswordRequest;
import com.nnk.chessena.data.remote.MessageResponse;
import com.nnk.chessena.data.remote.LoginRequest;
import com.nnk.chessena.data.remote.LoginResponse;
import com.nnk.chessena.data.remote.MatchItem;
import com.nnk.chessena.data.remote.RankingItem;
import com.nnk.chessena.data.remote.RegisterRequest;
import com.nnk.chessena.data.remote.UpdateProfileRequest;
import com.nnk.chessena.data.remote.UserDto;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.json.JSONObject;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Response;

/**
 * Mọi lời gọi server đi qua đây. Kết quả trả về qua [Callback] trên luồng chính (Retrofit enqueue).
 */
public class ChessRepository {

    /** Kết quả bất đồng bộ: thành công (data) hoặc lỗi (thông báo tiếng Việt). */
    public interface Callback<T> {
        void onSuccess(T data);

        void onError(String message);
    }

    private interface Mapper<A, B> {
        B map(A value) throws Exception;
    }

    private final ApiService api;
    private final SessionStore session;
    private final Context context;

    public ChessRepository(Context context, ApiService api, SessionStore session) {
        this.context = context.getApplicationContext();
        this.api = api;
        this.session = session;
    }

    /** Lưu token + tên người dùng mà server trả về (dùng chung cho đăng nhập và đăng ký). */
    private UserDto saveSession(LoginResponse res) {
        session.save(res.token, res.user.username);
        return res.user;
    }

    public void login(String username, String password, Callback<UserDto> cb) {
        execute(api.login(new LoginRequest(username.trim(), password)), this::saveSession, cb);
    }

    /** Đăng ký xong server trả luôn token, nên người dùng được đăng nhập ngay. */
    public void register(RegisterRequest req, Callback<UserDto> cb) {
        execute(api.register(req), this::saveSession, cb);
    }

    public void me(Callback<UserDto> cb) {
        execute(api.me(), user -> user, cb);
    }

    public void updateProfile(UpdateProfileRequest req, Callback<UserDto> cb) {
        execute(api.updateProfile(req), user -> user, cb);
    }

    public void changePassword(String oldPassword, String newPassword, Callback<String> cb) {
        execute(api.changePassword(new ChangePasswordRequest(oldPassword, newPassword)),
                (MessageResponse res) -> res != null && res.message != null ? res.message : ChessenaApp.text(R.string.msg_password_changed), cb);
    }

    public void history(String username, Callback<List<MatchItem>> cb) {
        execute(api.history(username), list -> {
            List<MatchItem> sorted = new ArrayList<>(list);
            sorted.sort(Comparator.comparing((MatchItem m) -> m.playedAt,
                    Comparator.nullsFirst(Comparator.<String>naturalOrder())).reversed());
            return sorted;
        }, cb);
    }

    public void ranking(Callback<List<RankingItem>> cb) {
        execute(api.ranking(), list -> {
            List<RankingItem> sorted = new ArrayList<>(list);
            sorted.sort((a, b) -> Double.compare(b.elo, a.elo));
            return sorted;
        }, cb);
    }

    public void logout() {
        session.clear();
    }

    private <A, B> void execute(Call<A> call, Mapper<A, B> mapper, Callback<B> cb) {
        if (!NetworkStatus.isOnline(context)) {
            cb.onError(NetworkStatus.offlineMessage());
            return;
        }
        call.enqueue(new retrofit2.Callback<A>() {
            @Override
            public void onResponse(Call<A> c, Response<A> response) {
                if (!response.isSuccessful()) {
                    cb.onError(httpError(response));
                    return;
                }
                B result;
                try {
                    result = mapper.map(response.body());
                } catch (Exception e) {
                    cb.onError(e.getMessage() != null ? e.getMessage() : ChessenaApp.text(R.string.error_generic));
                    return;
                }
                cb.onSuccess(result);
            }

            @Override
            public void onFailure(Call<A> c, Throwable t) {
                if (t instanceof IOException) {
                    cb.onError(ChessenaApp.text(R.string.error_server_unreachable));
                } else {
                    cb.onError(t.getMessage() != null ? t.getMessage() : ChessenaApp.text(R.string.error_generic));
                }
            }
        });
    }

    private String httpError(Response<?> response) {
        int code = response.code();
        String body = null;
        try (ResponseBody errorBody = response.errorBody()) {
            if (errorBody != null) {
                body = errorBody.string();
                if (body.length() > 200) body = body.substring(0, 200);
            }
        } catch (IOException ignored) {
            // không đọc được nội dung lỗi – dùng thông báo mặc định
        }
        String serverMsg = messageFrom(body);
        String msg;
        if (serverMsg != null) {
            // server trả {"message": "..."} (tiếng Việt), vd "Tên đăng nhập đã có người dùng"
            msg = serverMsg;
        } else if (code == 401 || code == 403) {
            msg = ChessenaApp.text(R.string.error_unauthorized);
        } else {
            msg = ChessenaApp.text(R.string.error_server_code, code);
        }
        if (code == 401) session.clear();
        return msg;
    }

    /** Lấy trường "message" trong nội dung lỗi JSON của server, null nếu không có */
    private static String messageFrom(String body) {
        if (body == null || !body.trim().startsWith("{")) return null;
        try {
            String m = new JSONObject(body).optString("message", "");
            return m.trim().isEmpty() ? null : m;
        } catch (Exception e) {
            return null;
        }
    }
}
