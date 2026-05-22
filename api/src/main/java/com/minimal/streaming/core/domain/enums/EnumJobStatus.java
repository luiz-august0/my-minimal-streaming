package com.minimal.streaming.core.domain.enums;

import com.minimal.streaming.core.domain.enums.base.IEnum;
import com.minimal.streaming.core.domain.enums.base.IEnumConverter;
import jakarta.persistence.Converter;

public enum EnumJobStatus implements IEnum {

    PENDING("PENDING"),
    PROCESSING("PROCESSING"),
    DONE("DONE"),
    FAILED("FAILED");

    private final String key;

    EnumJobStatus(String key) {
        this.key = key;
    }

    @Override
    public Object getKey() {
        return key;
    }

    @Override
    public String getValue() {
        return key;
    }

    @Converter(autoApply = true)
    public static class JobStatusConverter implements IEnumConverter<EnumJobStatus, String> {
        @Override
        public EnumJobStatus[] getValues() {
            return EnumJobStatus.values();
        }
    }
}
