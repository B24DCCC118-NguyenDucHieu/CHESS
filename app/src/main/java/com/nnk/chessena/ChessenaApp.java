package com.nnk.chessena;

import android.app.Application;
import android.content.Context;

import com.nnk.chessena.data.ChessRepository;
import com.nnk.chessena.data.local.SessionStore;
import com.nnk.chessena.data.local.SettingsStore;
import com.nnk.chessena.data.remote.ApiClient;
import com.nnk.chessena.data.socket.OnlineGameClient;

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
        repository = new ChessRepository(ApiClient.create(() -> session.getCachedToken()), session);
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
