package com.greenloop.common;

import org.springframework.http.HttpStatus;

public class BizException extends RuntimeException {
    private final int code;
    private final HttpStatus status;

    public BizException(int code, HttpStatus status, String message) {
        super(message);
        this.code = code;
        this.status = status;
    }

    public static BizException badRequest(String message) {
        return new BizException(40001, HttpStatus.BAD_REQUEST, message);
    }

    public static BizException unauthorized(String message) {
        return new BizException(40101, HttpStatus.UNAUTHORIZED, message);
    }

    public static BizException forbidden(String message) {
        return new BizException(40301, HttpStatus.FORBIDDEN, message);
    }

    public static BizException notFound(String message) {
        return new BizException(40401, HttpStatus.NOT_FOUND, message);
    }

    public static BizException conflict(int code, String message) {
        return new BizException(code, HttpStatus.CONFLICT, message);
    }

    public int getCode() {
        return code;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
