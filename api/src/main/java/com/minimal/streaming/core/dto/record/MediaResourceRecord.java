package com.minimal.streaming.core.dto.record;

import java.io.InputStream;

public record MediaResourceRecord(InputStream stream, String contentType, long contentLength) {
}
