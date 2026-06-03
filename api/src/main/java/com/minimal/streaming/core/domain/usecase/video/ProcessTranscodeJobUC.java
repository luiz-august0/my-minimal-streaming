package com.minimal.streaming.core.domain.usecase.video;

import com.minimal.streaming.core.domain.entity.RenditionEntity;
import com.minimal.streaming.core.domain.entity.TranscodeJobEntity;
import com.minimal.streaming.core.domain.entity.VideoEntity;
import com.minimal.streaming.core.domain.service.TranscodeJobPersistenceService;
import com.minimal.streaming.core.gateway.media.MediaProbeGTW;
import com.minimal.streaming.core.gateway.media.TranscoderGTW;
import com.minimal.streaming.infra.config.streaming.StreamingConfig;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.control.ActivateRequestContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

@Slf4j
@ApplicationScoped
@RequiredArgsConstructor
public class ProcessTranscodeJobUC {

    private final MediaProbeGTW mediaProbeGTW;
    private final TranscoderGTW transcoderGTW;
    private final TranscodeJobPersistenceService persistenceService;
    private final StreamingConfig streamingConfig;

    @ActivateRequestContext
    public void execute(TranscodeJobEntity job) {
        VideoEntity video = persistenceService.markStarted(job);
        try {
            var probe = mediaProbeGTW.probe(video.getSourceObjectKey());

            List<TranscoderGTW.RenditionSpec> ladder = streamingConfig.parsedLadder().stream()
                    .filter(e -> resolveHeight(e.label()) <= probe.height())
                    .map(e -> new TranscoderGTW.RenditionSpec(e.label(), resolveHeight(e.label()), e.bitrateKbps()))
                    .toList();

            if (ladder.isEmpty()) {
                ladder = List.of(streamingConfig.parsedLadder().stream()
                        .map(e -> new TranscoderGTW.RenditionSpec(e.label(), resolveHeight(e.label()), e.bitrateKbps()))
                        .toList().getFirst());
            }

            var result = transcoderGTW.transcode(video.getId(), video.getSourceObjectKey(), ladder, streamingConfig.segmentDuration());

            List<RenditionEntity> renditions = result.renditions().stream()
                    .map(r -> {
                        var re = new RenditionEntity();
                        re.setVideoId(video.getId());
                        re.setLabel(r.label());
                        re.setWidth(r.width());
                        re.setHeight(r.height());
                        re.setVideoBitrateKbps(r.bitrateKbps());
                        re.setVideoCodec("h264");
                        re.setAudioCodec("aac");
                        re.setSegmentBaseKey(r.segmentBaseKey());
                        return re;
                    })
                    .toList();

            persistenceService.markCompleted(
                    video.getId(), job.getId(), probe.durationSeconds(),
                    renditions, result.dashManifestKey(), result.hlsManifestKey());
            log.info("Vídeo {} processado com sucesso ({} renditions)", video.getId(), renditions.size());
        } catch (Exception e) {
            log.error("Erro ao processar vídeo {}: {}", video.getId(), e.getMessage(), e);
            persistenceService.markFailed(video.getId(), job.getId(),
                    "Falha na transcodificação: " + sanitize(e.getMessage()));
        }
    }

    private int resolveHeight(String label) {
        return Integer.parseInt(label.replace("p", ""));
    }

    private String sanitize(String msg) {
        if (msg == null) return "erro desconhecido";
        return msg.length() > 200 ? msg.substring(0, 200) : msg;
    }
}
