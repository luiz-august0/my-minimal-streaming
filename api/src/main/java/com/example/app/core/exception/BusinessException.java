package com.example.app.core.exception;

import com.example.app.core.exception.enums.EnumBusinessException;

public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }

    public BusinessException(EnumBusinessException exception) {
        super(exception.getMessage());
    }

}
