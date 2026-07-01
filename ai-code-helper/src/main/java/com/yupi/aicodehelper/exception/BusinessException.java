package com.yupi.aicodehelper.exception;

/**
 * 业务异常（前端可直接展示的异常）
 */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }

    public BusinessException(String message, Throwable cause) {
        super(message, cause);
    }
}