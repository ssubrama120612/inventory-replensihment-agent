package com.inventory.core.exception;

import com.inventory.core.enums.ErrorCode;
import org.springframework.http.HttpStatus;

import java.util.Map;

/** A business rule violation that should be reported to the caller. */
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;
    private final HttpStatus status;
    private final Map<String, Object> details;

    public BusinessException(ErrorCode errorCode, HttpStatus status, String message, Map<String, Object> details) {
        super(message);
        this.errorCode = errorCode;
        this.status = status;
        this.details = details;
    }

    public static BusinessException conflict(ErrorCode code, String message, Map<String, Object> details) {
        return new BusinessException(code, HttpStatus.CONFLICT, message, details);
    }

    public static BusinessException badRequest(ErrorCode code, String message, Map<String, Object> details) {
        return new BusinessException(code, HttpStatus.BAD_REQUEST, message, details);
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public Map<String, Object> getDetails() {
        return details;
    }
}
