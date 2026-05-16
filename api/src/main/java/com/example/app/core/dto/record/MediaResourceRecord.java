package com.example.app.core.dto.record;

import java.io.InputStream;

public record MediaResourceRecord(InputStream stream, String contentType, long contentLength) {
}
