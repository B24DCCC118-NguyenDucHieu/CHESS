package com.nnk.chessena.data.remote;

/** result: "WHITE_WIN" | "BLACK_WIN" | "DRAW" */
public class MatchResultRequest {
    public String whiteUsername;
    public String blackUsername;
    public String result;

    public MatchResultRequest(String whiteUsername, String blackUsername, String result) {
        this.whiteUsername = whiteUsername;
        this.blackUsername = blackUsername;
        this.result = result;
    }
}
