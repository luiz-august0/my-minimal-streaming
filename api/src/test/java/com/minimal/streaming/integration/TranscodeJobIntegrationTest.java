package com.minimal.streaming.integration;

import com.minimal.streaming.core.domain.entity.TranscodeJobEntity;
import com.minimal.streaming.core.domain.entity.VideoEntity;
import com.minimal.streaming.core.domain.enums.EnumJobStatus;
import com.minimal.streaming.core.domain.enums.EnumVideoStatus;
import com.minimal.streaming.core.domain.usecase.video.ProcessTranscodeJobUC;
import com.minimal.streaming.core.gateway.media.MediaProbeGTW;
import com.minimal.streaming.core.gateway.media.TranscoderGTW;
import com.minimal.streaming.core.repository.RenditionRepository;
import com.minimal.streaming.core.repository.TranscodeJobRepository;
import com.minimal.streaming.core.repository.VideoRepository;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@QuarkusTest
@DisplayName("Testes de integração — processamento de job")
class TranscodeJobIntegrationTest extends BaseIntegrationTest {

    @InjectMock
    TranscoderGTW transcoderGTW;

    @InjectMock
    MediaProbeGTW mediaProbeGTW;

    @Inject
    ProcessTranscodeJobUC processTranscodeJobUC;

    @Inject
    VideoRepository videoRepository;

    @Inject
    TranscodeJobRepository transcodeJobRepository;

    @Inject
    RenditionRepository renditionRepository;

    @Test
    @DisplayName("Deve processar job e levar vídeo a READY com renditions e manifestos")
    @Transactional
    void shouldProcessJobAndReachReady() {
        UUID videoId = UUID.randomUUID();

        var video = new VideoEntity();
        video.setTitle("test.mp4");
        video.setStatus(EnumVideoStatus.PENDING);
        video.setSourceObjectKey("videos/" + videoId + "/source/test.mp4");
        videoRepository.save(video);

        var job = new TranscodeJobEntity();
        job.setVideoId(video.getId());
        job.setStatus(EnumJobStatus.PENDING);
        job.setAttempts(0);
        transcodeJobRepository.save(job);

        when(mediaProbeGTW.probe(anyString()))
                .thenReturn(new MediaProbeGTW.ProbeResult(1280, 720, 300));

        String segBase360 = "videos/" + video.getId() + "/cmaf/360p";
        String segBase720 = "videos/" + video.getId() + "/cmaf/720p";
        when(transcoderGTW.transcode(eq(video.getId()), anyString(), any(), anyInt()))
                .thenReturn(new TranscoderGTW.TranscodeResult(
                        List.of(
                                new TranscoderGTW.RenditionOutput("360p", 640, 360, 800, segBase360),
                                new TranscoderGTW.RenditionOutput("720p", 1280, 720, 2800, segBase720)
                        ),
                        "videos/" + video.getId() + "/manifest.mpd",
                        "videos/" + video.getId() + "/master.m3u8"
                ));

        processTranscodeJobUC.execute(job);

        var updatedVideo = videoRepository.findById(video.getId()).orElseThrow();
        assertThat(updatedVideo.getStatus()).isEqualTo(EnumVideoStatus.READY);
        assertThat(updatedVideo.getDashManifestKey()).isNotNull();
        assertThat(updatedVideo.getHlsManifestKey()).isNotNull();

        var renditions = renditionRepository.findByVideoId(video.getId());
        assertThat(renditions).hasSizeGreaterThanOrEqualTo(1);
    }
}
