package com.nnk.chessena;

import android.app.Application;
import android.app.LocaleManager;
import android.os.Build;
import android.os.LocaleList;
import android.content.Context;
import android.content.res.Configuration;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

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

    /** Ngôn ngữ hỗ trợ: tiếng Việt (mặc định) và tiếng Anh */
    public static final String LANG_VI = "vi";
    public static final String LANG_EN = "en";

    private static ChessenaApp instance;
    /** Context theo ngôn ngữ đang chọn, dùng cho chuỗi tạo ngoài Activity (ViewModel, Repository...) */
    private Context localized;
    private String localizedTag;

    public static ChessenaApp from(Context context) {
        return (ChessenaApp) context.getApplicationContext();
    }

    /**
     * Lấy chuỗi theo ngôn ngữ người dùng chọn trong app. Dùng ở ViewModel / Repository:
     * trên Android < 13, Context của Application không đổi theo ngôn ngữ chọn trong app.
     */
    public static String text(@StringRes int id, Object... args) {
        return instance.localizedContext().getString(id, args);
    }

    /** Ngôn ngữ đang dùng: LANG_VI hoặc LANG_EN */
    public static String language() {
        LocaleListCompat list = appLocales();
        return !list.isEmpty() && list.get(0) != null && LANG_EN.equals(list.get(0).getLanguage()) ? LANG_EN : LANG_VI;
    }

    /** Đổi ngôn ngữ của app (các màn đang mở tự tạo lại) */
    public static void setLanguage(String tag) {
        if (Build.VERSION.SDK_INT >= 33) {
            // gọi thẳng hệ thống: AppCompat bỏ qua lệnh này khi chưa có Activity nào (vd. trong Application.onCreate)
            instance.getSystemService(LocaleManager.class).setApplicationLocales(LocaleList.forLanguageTags(tag));
        } else {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag));
        }
    }

    private static LocaleListCompat appLocales() {
        if (Build.VERSION.SDK_INT >= 33) {
            return LocaleListCompat.wrap(instance.getSystemService(LocaleManager.class).getApplicationLocales());
        }
        return AppCompatDelegate.getApplicationLocales();
    }

    private synchronized Context localizedContext() {
        String tag = language();
        if (localized == null || !tag.equals(localizedTag)) {
            Configuration c = new Configuration(getResources().getConfiguration());
            c.setLocale(new java.util.Locale(tag));
            localized = createConfigurationContext(c);
            localizedTag = tag;
        }
        return localized;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        // chưa chọn ngôn ngữ lần nào -> dùng tiếng Việt, kể cả khi máy để tiếng Anh
        if (appLocales().isEmpty()) setLanguage(LANG_VI);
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
