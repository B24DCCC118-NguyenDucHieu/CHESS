package com.nnk.chessena.ui.screens.ranking;

import com.nnk.chessena.data.remote.RankingItem;

import java.util.Collections;
import java.util.List;

public class RankingUiState {
    public final boolean loading;
    public final List<RankingItem> items;
    public final String error;

    public RankingUiState(boolean loading, List<RankingItem> items, String error) {
        this.loading = loading;
        this.items = items;
        this.error = error;
    }

    public static RankingUiState initial() {
        return new RankingUiState(true, Collections.emptyList(), null);
    }
}
