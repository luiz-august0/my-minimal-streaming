package com.minimal.streaming.core.gateway.media;

import java.util.List;
import java.util.UUID;

public interface TranscoderGTW {

    TranscodeResult transcode(UUID videoId, String sourceKey, List<RenditionSpec> ladder, int segmentDuration);

    record RenditionSpec(String label, int height, int bitrateKbps) {
    }

    record RenditionOutput(String label, int width, int height, int bitrateKbps, String segmentBaseKey) {
    }

    record TranscodeResult(
            List<RenditionOutput> renditions,
            String dashManifestKey,
            String hlsManifestKey
    ) {
    }
}
