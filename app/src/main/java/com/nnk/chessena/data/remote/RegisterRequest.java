package com.nnk.chessena.data.remote;

public class RegisterRequest {
    public String username;
    public String email;
    public String password;
    public String nationality;
    public Integer birthYear;

    public RegisterRequest(String username, String email, String password, String nationality, Integer birthYear) {
        this.username = username;
        this.email = email;
        this.password = password;
        this.nationality = nationality;
        this.birthYear = birthYear;
    }
}
