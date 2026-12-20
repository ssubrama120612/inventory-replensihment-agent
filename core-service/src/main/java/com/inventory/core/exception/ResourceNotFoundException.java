package com.inventory.core.exception;

import com.inventory.core.enums.ErrorCode;
import org.springframework.http.HttpStatus;

import java.util.Map;

/** Thrown when a requested resource does not exist (HTTP 404). */
public class ResourceNotFoundException extends BusinessException {

    public ResourceNotFoundException(ErrorCode errorCode, String message, Map<String, Object> details) {
        super(errorCode, HttpStatus.NOT_FOUND, message, details);
    }
}
