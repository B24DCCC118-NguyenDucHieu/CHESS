package com.nnk.chessena.ui.screens.play;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/** Kiểm tra tên bạn bè khi thách đấu trực tuyến. */
public class FriendChallengeTest {

    @Test
    public void emptyNameIsRequired() {
        assertEquals("required", PlaySetupActivity.friendError("  ", "tester1"));
        assertEquals("required", PlaySetupActivity.friendError(null, "tester1"));
    }

    @Test
    public void cannotChallengeYourself() {
        assertEquals("self", PlaySetupActivity.friendError(" Tester1 ", "tester1"));
    }

    @Test
    public void otherNameIsValid() {
        assertNull(PlaySetupActivity.friendError("tester2", "tester1"));
    }
}
