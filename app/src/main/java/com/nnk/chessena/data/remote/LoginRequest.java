package com.nnk.chessena.data.remote;

/*
 * DTO khớp với Spring Boot backend.
 */
public class LoginRequest {
    public String username;
    public String password;

    public LoginRequest(String username, String password) {
        this.username = username;
        this.password = password;
    }
}
