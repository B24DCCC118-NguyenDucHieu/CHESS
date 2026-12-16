package com.nnk.chessena;

import android.app.Application;
import android.content.Context;

import androidx.annotation.NonNull;

import com.nnk.chessena.data.ChessRepository;
import com.nnk.chessena.data.local.SessionStore;
import com.nnk.chessena.data.local.SettingsStore;
import com.nnk.chessena.data.remote.ApiClient;
import com.nnk.chessena.data.socket.OnlineGameClient;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/** Service locator đơn giản (không dùng Hilt cho gọn, dễ giải thích khi bảo vệ). */
public class ChessenaApp extends Application {
    private SessionStore session;
    private SettingsStore settings;
    private ChessRepository repository;

    public static ChessenaApp from(Context context) {
        return (ChessenaApp) context.getApplicationContext();
    }

    @Override
    public void onCreate() {
        super.onCreate();
        session = new SessionStore(this);
        settings = new SettingsStore(this);
        repository = new ChessRepository(this, ApiClient.create(() -> session.getCachedToken()), session);
        wakeUpServers();
    }

    /**
     * Server deploy miễn phí sẽ ngủ khi lâu không có ai dùng và mất khoảng 1 phút để dậy.
     * Gọi trước một request khi mở app để lúc người dùng đăng nhập / chơi online server đã sẵn sàng.
     */
    private void wakeUpServers() {
        OkHttpClient client = new OkHttpClient.Builder()
                .callTimeout(90, TimeUnit.SECONDS)
                .build();
        Callback ignore = new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) {
                response.close();
            }
        };
        String socketUrl = BuildConfig.SOCKET_URL.endsWith("/") ? BuildConfig.SOCKET_URL : BuildConfig.SOCKET_URL + "/";
        client.newCall(new Request.Builder().url(BuildConfig.API_BASE_URL + "api/health").build()).enqueue(ignore);
        client.newCall(new Request.Builder().url(socketUrl + "health").build()).enqueue(ignore);
    }

    public SessionStore getSession() {
        return session;
    }

    public SettingsStore getSettings() {
        return settings;
    }

    public ChessRepository getRepository() {
        return repository;
    }

    /** Mỗi ván online tạo client mới */
    public OnlineGameClient newOnlineClient() {
        return new OnlineGameClient();
    }
}
