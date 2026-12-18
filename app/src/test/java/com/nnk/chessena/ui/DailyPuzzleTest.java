package com.nnk.chessena.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.nnk.chessena.data.local.PuzzleProgressStore;
import com.nnk.chessena.ui.screens.puzzle.Puzzles;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

/** Câu đố hằng ngày và chuỗi ngày giải liên tiếp. */
public class DailyPuzzleTest {

    @Test
    public void dailyIndexCoversEveryPuzzle() {
        int n = Puzzles.PUZZLES.size();
        Set<Integer> seen = new HashSet<>();
        for (long day = 20_000; day < 20_000 + n; day++) {
            int i = Puzzles.dailyIndex(day);
            assertTrue(i >= 0 && i < n);
            seen.add(i);
        }
        assertEquals("mỗi câu xuất hiện đúng một lần trong " + n + " ngày", n, seen.size());
        assertTrue(Puzzles.dailyIndex(-5) >= 0);
    }

    @Test
    public void streakContinuesOnlyOnConsecutiveDays() {
        assertEquals(1, PuzzleProgressStore.nextStreak(Long.MIN_VALUE, 0, 100)); // lần đầu
        assertEquals(4, PuzzleProgressStore.nextStreak(99, 3, 100));             // hôm qua có giải
        assertEquals(1, PuzzleProgressStore.nextStreak(97, 3, 100));             // bỏ ngày → làm lại
        assertEquals(3, PuzzleProgressStore.nextStreak(100, 3, 100));            // giải lại trong ngày
    }

    @Test
    public void visibleStreakResetsAfterMissedDay() {
        assertEquals(3, PuzzleProgressStore.visibleStreak(100, 3, 100));
        assertEquals(3, PuzzleProgressStore.visibleStreak(99, 3, 100)); // hôm nay chưa giải nhưng chuỗi còn
        assertEquals(0, PuzzleProgressStore.visibleStreak(98, 3, 100));
    }
}
