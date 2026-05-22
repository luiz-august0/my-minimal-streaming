package com.minimal.streaming.core.exception.enums;

public enum EnumBusinessException {
    ;

    private final String message;

    EnumBusinessException(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }
}
