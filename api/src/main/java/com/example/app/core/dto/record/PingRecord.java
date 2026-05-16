package com.example.app.core.dto.record;

import java.time.Instant;

public record PingRecord(String message, Instant timestamp) {
}
