package com.nnk.chessena.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

/** Lưu cài đặt bằng SharedPreferences, phát thay đổi qua LiveData. */
public class SettingsStore {
    private static final String PREFS = "settings";
    private static final String THEME = "board_theme";
    private static final String SOUND = "sound";
    private static final String COORDS = "coords";
    private static final String HIGHLIGHT = "highlight";

    private final SharedPreferences prefs;
    private final MutableLiveData<AppSettings> settings;

    public SettingsStore(Context context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        settings = new MutableLiveData<>(load());
    }

    public LiveData<AppSettings> getSettings() {
        return settings;
    }

    public AppSettings load() {
        BoardTheme theme = BoardTheme.GREEN;
        String name = prefs.getString(THEME, null);
        if (name != null) {
            for (BoardTheme t : BoardTheme.values()) {
                if (t.name().equals(name)) theme = t;
            }
        }
        return new AppSettings(
                theme,
                prefs.getBoolean(SOUND, true),
                prefs.getBoolean(COORDS, true),
                prefs.getBoolean(HIGHLIGHT, true)
        );
    }

    public void setTheme(BoardTheme t) {
        prefs.edit().putString(THEME, t.name()).apply();
        settings.setValue(load());
    }

    public void setSound(boolean v) {
        prefs.edit().putBoolean(SOUND, v).apply();
        settings.setValue(load());
    }

    public void setCoordinates(boolean v) {
        prefs.edit().putBoolean(COORDS, v).apply();
        settings.setValue(load());
    }

    public void setHighlight(boolean v) {
        prefs.edit().putBoolean(HIGHLIGHT, v).apply();
        settings.setValue(load());
    }
}
