package com.minimal.streaming.core.exception;

import com.minimal.streaming.core.exception.enums.EnumBusinessException;

public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }

    public BusinessException(EnumBusinessException exception) {
        super(exception.getMessage());
    }

}
