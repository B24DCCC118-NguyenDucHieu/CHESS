package com.nnk.chessena.ui.screens.ranking;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.nnk.chessena.ChessenaApp;
import com.nnk.chessena.data.ChessRepository;
import com.nnk.chessena.data.remote.RankingItem;

import java.util.Collections;
import java.util.List;

public class RankingViewModel extends AndroidViewModel {

    private final ChessRepository repo;
    private final MutableLiveData<RankingUiState> state = new MutableLiveData<>(RankingUiState.initial());

    public RankingViewModel(@NonNull Application application) {
        super(application);
        repo = ((ChessenaApp) application).getRepository();
        load();
    }

    public LiveData<RankingUiState> getState() {
        return state;
    }

    public void load() {
        RankingUiState cur = state.getValue();
        state.setValue(new RankingUiState(true, cur != null ? cur.items : Collections.emptyList(), null));
        repo.ranking(new ChessRepository.Callback<List<RankingItem>>() {
            @Override
            public void onSuccess(List<RankingItem> data) {
                state.setValue(new RankingUiState(false, data, null));
            }

            @Override
            public void onError(String message) {
                state.setValue(new RankingUiState(false, Collections.emptyList(), message));
            }
        });
    }
}
