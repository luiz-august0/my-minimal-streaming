package com.minimal.streaming.core.domain.enums.base;

import com.minimal.streaming.core.util.StringUtil;
import jakarta.persistence.AttributeConverter;

import java.util.stream.Stream;

public interface IEnumConverter<ConcreteEnum extends IEnum, DatabaseType> extends AttributeConverter<ConcreteEnum, DatabaseType> {

    ConcreteEnum[] getValues();

    @SuppressWarnings("unchecked")
    default DatabaseType convertToDatabaseColumn(ConcreteEnum concreteEnum) {
        if (concreteEnum != null) {
            return (DatabaseType) concreteEnum.getKey();
        }

        return null;
    }

    default ConcreteEnum convertToEntityAttribute(DatabaseType key) {
        if (key != null && StringUtil.isNotNullOrEmpty(key.toString())) {
            return Stream.of(getValues())
                    .filter(iEnum -> iEnum.getKey().toString().equals(key.toString()))
                    .findFirst()
                    .orElse(null);
        }

        return null;
    }

}