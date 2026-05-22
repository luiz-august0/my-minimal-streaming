package com.minimal.streaming.core.dto.record;

import com.minimal.streaming.core.domain.enums.EnumVideoStatus;

import java.util.Date;
import java.util.UUID;

public record VideoListItemRecord(UUID id, String title, EnumVideoStatus status, Date createdAt) {
}
