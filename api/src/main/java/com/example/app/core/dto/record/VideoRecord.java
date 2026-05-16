package com.example.app.core.dto.record;

import com.example.app.core.domain.enums.EnumVideoStatus;

import java.util.List;
import java.util.UUID;

public record VideoRecord(
        UUID id,
        String title,
        EnumVideoStatus status,
        String errorMessage,
        Integer durationSeconds,
        List<RenditionRecord> renditions,
        String dashUrl,
        String hlsUrl
) {
}
