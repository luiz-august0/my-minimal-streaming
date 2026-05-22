package com.minimal.streaming.core.dto.record;

import com.minimal.streaming.core.domain.enums.EnumVideoStatus;

import java.util.UUID;

public record UploadResultRecord(UUID id, EnumVideoStatus status) {
}
