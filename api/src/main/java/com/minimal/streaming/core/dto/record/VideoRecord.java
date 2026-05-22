package com.minimal.streaming.core.dto.record;

import com.minimal.streaming.core.domain.enums.EnumVideoStatus;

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
