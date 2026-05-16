package com.example.app.core.exception.enums;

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
