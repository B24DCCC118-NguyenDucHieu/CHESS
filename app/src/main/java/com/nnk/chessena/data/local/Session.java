package com.nnk.chessena.data.local;

import java.util.Objects;

/** Phiên đăng nhập: JWT + tên người dùng (null khi chưa đăng nhập). */
public final class Session {
    public final String token;
    public final String username;

    public Session(String token, String username) {
        this.token = token;
        this.username = username;
    }

    public boolean isLoggedIn() {
        return token != null && !token.trim().isEmpty();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Session)) return false;
        Session s = (Session) o;
        return Objects.equals(token, s.token) && Objects.equals(username, s.username);
    }

    @Override
    public int hashCode() {
        return Objects.hash(token, username);
    }
}
