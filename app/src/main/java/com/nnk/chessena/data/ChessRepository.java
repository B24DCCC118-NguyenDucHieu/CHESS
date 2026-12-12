package com.nnk.chessena.data;

import com.nnk.chessena.data.local.SessionStore;
import com.nnk.chessena.data.remote.ApiService;
import com.nnk.chessena.data.remote.LoginRequest;
import com.nnk.chessena.data.remote.LoginResponse;
import com.nnk.chessena.data.remote.MatchItem;
import com.nnk.chessena.data.remote.MatchResultRequest;
import com.nnk.chessena.data.remote.RankingItem;
import com.nnk.chessena.data.remote.RegisterRequest;
import com.nnk.chessena.data.remote.UserDto;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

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

    public ChessRepository(ApiService api, SessionStore session) {
        this.api = api;
        this.session = session;
    }

    public void login(String username, String password, Callback<UserDto> cb) {
        Mapper<LoginResponse, UserDto> saveSession = res -> {
            session.save(res.token, res.user.username);
            return res.user;
        };
        execute(api.login(new LoginRequest(username.trim(), password)), saveSession, cb);
    }

    public void register(RegisterRequest req, Callback<UserDto> cb) {
        execute(api.register(req), user -> user, cb);
    }

    public void me(Callback<UserDto> cb) {
        execute(api.me(), user -> user, cb);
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
            sorted.sort((a, b) -> Integer.compare(b.elo, a.elo));
            return sorted;
        }, cb);
    }

    public void postResult(String white, String black, String result, Callback<Void> cb) {
        execute(api.postResult(new MatchResultRequest(white, black, result)), body -> null, cb);
    }

    public void logout() {
        session.clear();
    }

    private <A, B> void execute(Call<A> call, Mapper<A, B> mapper, Callback<B> cb) {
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
                    cb.onError(e.getMessage() != null ? e.getMessage() : "Có lỗi xảy ra");
                    return;
                }
                cb.onSuccess(result);
            }

            @Override
            public void onFailure(Call<A> c, Throwable t) {
                if (t instanceof IOException) {
                    cb.onError("Không kết nối được máy chủ. Kiểm tra mạng và địa chỉ server.");
                } else {
                    cb.onError(t.getMessage() != null ? t.getMessage() : "Có lỗi xảy ra");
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
        String msg;
        if (code == 401 || code == 403) {
            msg = "Sai tài khoản/mật khẩu hoặc phiên đăng nhập đã hết hạn";
        } else if (body != null && !body.trim().isEmpty()) {
            msg = body;
        } else {
            msg = "Lỗi máy chủ (" + code + ")";
        }
        if (code == 401) session.clear();
        return msg;
    }
}
