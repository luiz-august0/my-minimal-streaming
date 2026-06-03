package com.minimal.streaming.infra.config.streaming;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;
import io.smallrye.config.WithName;

import java.util.List;

@ConfigMapping(prefix = "app.streaming")
public interface StreamingConfig {

    @WithName("ladder")
    @WithDefault("360p:800,720p:2800,1080p:5000")
    String ladder();

    @WithName("segment-duration")
    @WithDefault("4")
    int segmentDuration();

    @WithName("concurrency")
    @WithDefault("2")
    int concurrency();

    @WithName("storage-root")
    @WithDefault("/data/streaming")
    String storageRoot();

    @WithName("storage.kind")
    @WithDefault("local")
    String storageKind();

    default List<LadderEntry> parsedLadder() {
        return java.util.Arrays.stream(ladder().split(","))
                .map(entry -> {
                    String[] parts = entry.trim().split(":");
                    return new LadderEntry(parts[0].trim(), Integer.parseInt(parts[1].trim()));
                })
                .toList();
    }

    record LadderEntry(String label, int bitrateKbps) {
    }
}
