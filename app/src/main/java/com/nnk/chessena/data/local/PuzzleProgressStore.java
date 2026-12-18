package com.nnk.chessena.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

/** Lưu id các câu đố đã giải (SharedPreferences), để tắt app mở lại vẫn còn. */
public class PuzzleProgressStore {
    private static final String PREFS = "puzzle_progress";
    private static final String SOLVED = "solved_ids";
    private static final String DAILY_LAST = "daily_last_day";
    private static final String DAILY_STREAK = "daily_streak";

    private final SharedPreferences prefs;

    public PuzzleProgressStore(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public Set<Integer> solvedIds() {
        Set<Integer> ids = new HashSet<>();
        for (String s : prefs.getStringSet(SOLVED, new HashSet<>())) {
            try {
                ids.add(Integer.parseInt(s));
            } catch (NumberFormatException ignored) {
                // bỏ qua giá trị hỏng
            }
        }
        return ids;
    }

    public boolean isSolved(int id) {
        return prefs.getStringSet(SOLVED, new HashSet<>()).contains(String.valueOf(id));
    }

    public void markSolved(int id) {
        // phải tạo Set mới: không được sửa trực tiếp Set do getStringSet trả về
        Set<String> ids = new HashSet<>(prefs.getStringSet(SOLVED, new HashSet<>()));
        if (ids.add(String.valueOf(id))) prefs.edit().putStringSet(SOLVED, ids).apply();
    }

    // ---------------- Câu đố hằng ngày ----------------

    public boolean isDailySolved(long today) {
        return prefs.getLong(DAILY_LAST, Long.MIN_VALUE) == today;
    }

    /** Chuỗi ngày đang giữ (giải hôm nay hoặc hôm qua thì còn, bỏ một ngày là về 0). */
    public int dailyStreak(long today) {
        return visibleStreak(prefs.getLong(DAILY_LAST, Long.MIN_VALUE), prefs.getInt(DAILY_STREAK, 0), today);
    }

    public void markDailySolved(long today) {
        long last = prefs.getLong(DAILY_LAST, Long.MIN_VALUE);
        if (last == today) return;
        prefs.edit()
                .putLong(DAILY_LAST, today)
                .putInt(DAILY_STREAK, nextStreak(last, prefs.getInt(DAILY_STREAK, 0), today))
                .apply();
    }

    /** Chuỗi mới sau khi giải câu hôm nay: nối tiếp nếu hôm qua cũng giải, không thì bắt đầu lại từ 1. */
    public static int nextStreak(long lastDay, int streak, long today) {
        if (lastDay == today) return streak;
        return lastDay == today - 1 ? streak + 1 : 1;
    }

    public static int visibleStreak(long lastDay, int streak, long today) {
        return lastDay == today || lastDay == today - 1 ? streak : 0;
    }
}
