package com.example.app.core.dto.record;

import com.example.app.core.domain.enums.EnumVideoStatus;

import java.util.UUID;

public record UploadResultRecord(UUID id, EnumVideoStatus status) {
}
