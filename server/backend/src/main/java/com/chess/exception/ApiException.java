package com.chess.exception;

import org.springframework.http.HttpStatus;

/** Lỗi nghiệp vụ trả về cho client: mã HTTP + thông báo (tiếng Việt, app hiện thẳng cho người dùng). */
public class ApiException extends RuntimeException {
    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
