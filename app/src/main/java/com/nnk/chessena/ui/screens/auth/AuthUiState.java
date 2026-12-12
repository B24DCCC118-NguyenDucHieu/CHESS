package com.nnk.chessena.ui.screens.auth;

public class AuthUiState {
    public final boolean loading;
    public final String error;
    public final boolean success;
    public final String info;

    public AuthUiState() {
        this(false, null, false, null);
    }

    public AuthUiState(boolean loading, String error, boolean success, String info) {
        this.loading = loading;
        this.error = error;
        this.success = success;
        this.info = info;
    }

    public static AuthUiState loading() {
        return new AuthUiState(true, null, false, null);
    }

    public static AuthUiState error(String message) {
        return new AuthUiState(false, message, false, null);
    }

    public static AuthUiState success(String info) {
        return new AuthUiState(false, null, true, info);
    }
}
