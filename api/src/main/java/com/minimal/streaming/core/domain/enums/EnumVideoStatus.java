package com.minimal.streaming.core.domain.enums;

import com.minimal.streaming.core.domain.enums.base.IEnum;
import com.minimal.streaming.core.domain.enums.base.IEnumConverter;
import jakarta.persistence.Converter;

public enum EnumVideoStatus implements IEnum {

    PENDING("PENDING"),
    PROCESSING("PROCESSING"),
    READY("READY"),
    FAILED("FAILED");

    private final String key;

    EnumVideoStatus(String key) {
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
    public static class VideoStatusConverter implements IEnumConverter<EnumVideoStatus, String> {
        @Override
        public EnumVideoStatus[] getValues() {
            return EnumVideoStatus.values();
        }
    }
}
