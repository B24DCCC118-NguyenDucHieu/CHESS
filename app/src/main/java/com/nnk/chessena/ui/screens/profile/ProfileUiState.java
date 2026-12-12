package com.nnk.chessena.ui.screens.profile;

import com.nnk.chessena.data.remote.MatchItem;
import com.nnk.chessena.data.remote.UserDto;

import java.util.Collections;
import java.util.List;

public class ProfileUiState {
    public boolean loggedIn = false;
    public boolean loading = false;
    public String username = null;
    public UserDto user = null;
    public List<MatchItem> history = Collections.emptyList();
    public String error = null;

    public int wins() {
        return count(1);
    }

    public int losses() {
        return count(-1);
    }

    public int draws() {
        return count(0);
    }

    private int count(int outcome) {
        int n = 0;
        for (MatchItem m : history) if (ProfileViewModel.outcomeFor(m, username) == outcome) n++;
        return n;
    }

    public ProfileUiState copy() {
        ProfileUiState s = new ProfileUiState();
        s.loggedIn = loggedIn;
        s.loading = loading;
        s.username = username;
        s.user = user;
        s.history = history;
        s.error = error;
        return s;
    }
}
