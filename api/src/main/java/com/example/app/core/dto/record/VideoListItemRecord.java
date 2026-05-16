package com.example.app.core.dto.record;

import com.example.app.core.domain.enums.EnumVideoStatus;

import java.util.Date;
import java.util.UUID;

public record VideoListItemRecord(UUID id, String title, EnumVideoStatus status, Date createdAt) {
}
