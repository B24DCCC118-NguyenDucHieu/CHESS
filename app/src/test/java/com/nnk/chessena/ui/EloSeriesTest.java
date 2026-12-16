package com.nnk.chessena.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.nnk.chessena.data.remote.MatchItem;
import com.nnk.chessena.ui.screens.profile.ProfileViewModel;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Dữ liệu biểu đồ Elo trong màn Hồ sơ. */
public class EloSeriesTest {

    private static MatchItem match(String white, String black, double wBefore, double wAfter,
                                   double bBefore, double bAfter) {
        MatchItem m = new MatchItem();
        m.playerWhiteUsername = white;
        m.playerBlackUsername = black;
        m.whiteEloBefore = wBefore;
        m.whiteEloAfter = wAfter;
        m.blackEloBefore = bBefore;
        m.blackEloAfter = bAfter;
        return m;
    }

    @Test
    public void emptyHistoryGivesNoPoints() {
        assertTrue(ProfileViewModel.eloSeries(Collections.emptyList(), "me").isEmpty());
    }

    @Test
    public void pointsGoFromOldestToNewest_followingMyColor() {
        // danh sách mới nhất đứng đầu, như server/ChessRepository trả về
        List<MatchItem> history = Arrays.asList(
                match("other", "ME", 1300, 1310, 1216, 1206),  // ván 2: cầm Đen, thua
                match("me", "other", 1200, 1216, 1300, 1284)); // ván 1: cầm Trắng, thắng

        assertEquals(Arrays.asList(1200.0, 1216.0, 1206.0), ProfileViewModel.eloSeries(history, "me"));
    }
}
