package com.nnk.chessena.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

/** Lưu id các câu đố đã giải (SharedPreferences), để tắt app mở lại vẫn còn. */
public class PuzzleProgressStore {
    private static final String PREFS = "puzzle_progress";
    private static final String SOLVED = "solved_ids";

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
}
