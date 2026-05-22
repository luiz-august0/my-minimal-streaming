package com.minimal.streaming.core.dto.record;

import java.time.Instant;

public record PingRecord(String message, Instant timestamp) {
}
