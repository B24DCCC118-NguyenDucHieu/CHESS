package com.nnk.chessena.data.remote;

/*
 * DTO khớp với Spring Boot backend của bản web
 * (xem chesswebsite/src/types.ts, MatchHistoryPage.tsx, EloRankingPage.tsx).
 */
public class LoginRequest {
    public String username;
    public String password;

    public LoginRequest(String username, String password) {
        this.username = username;
        this.password = password;
    }
}
