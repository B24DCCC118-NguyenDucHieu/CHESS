package com.nnk.chessena.data.local;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Looper;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

/** Thay cho localStorage("token"/"username") của bản web – lưu bằng SharedPreferences. */
public class SessionStore {
    private static final String PREFS = "session";
    private static final String TOKEN = "token";
    private static final String USERNAME = "username";

    private final SharedPreferences prefs;
    private final MutableLiveData<Session> session;

    /** Token đọc nhanh cho OkHttp interceptor (chạy trên luồng mạng). */
    private volatile String cachedToken;

    public SessionStore(Context context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        Session current = load();
        cachedToken = current.token;
        session = new MutableLiveData<>(current);
    }

    /** Theo dõi phiên đăng nhập (giao diện tự cập nhật khi đăng nhập/đăng xuất). */
    public LiveData<Session> getSession() {
        return session;
    }

    public String getCachedToken() {
        return cachedToken;
    }

    public Session load() {
        return new Session(prefs.getString(TOKEN, null), prefs.getString(USERNAME, null));
    }

    public void save(String token, String username) {
        cachedToken = token;
        prefs.edit().putString(TOKEN, token).putString(USERNAME, username).apply();
        publish();
    }

    public void clear() {
        cachedToken = null;
        prefs.edit().clear().apply();
        publish();
    }

    private void publish() {
        Session s = load();
        if (Looper.myLooper() == Looper.getMainLooper()) session.setValue(s);
        else session.postValue(s);
    }
}
