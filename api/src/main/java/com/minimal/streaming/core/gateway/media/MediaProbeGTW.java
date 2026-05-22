package com.minimal.streaming.core.gateway.media;

public interface MediaProbeGTW {

    ProbeResult probe(String sourceKey);

    record ProbeResult(int width, int height, int durationSeconds) {
    }
}
