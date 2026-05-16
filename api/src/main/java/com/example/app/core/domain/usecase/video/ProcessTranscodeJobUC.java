package com.example.app.core.domain.usecase.video;

import com.example.app.core.domain.entity.RenditionEntity;
import com.example.app.core.domain.entity.TranscodeJobEntity;
import com.example.app.core.domain.entity.VideoEntity;
import com.example.app.core.domain.enums.EnumJobStatus;
import com.example.app.core.domain.service.VideoStateService;
import com.example.app.core.gateway.media.MediaProbeGTW;
import com.example.app.core.gateway.media.TranscoderGTW;
import com.example.app.core.repository.RenditionRepository;
import com.example.app.core.repository.TranscodeJobRepository;
import com.example.app.core.repository.VideoRepository;
import com.example.app.infra.config.streaming.StreamingConfig;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Date;
import java.util.List;

@Slf4j
@ApplicationScoped
@RequiredArgsConstructor
public class ProcessTranscodeJobUC {

    private final MediaProbeGTW mediaProbeGTW;
    private final TranscoderGTW transcoderGTW;
    private final VideoRepository videoRepository;
    private final TranscodeJobRepository transcodeJobRepository;
    private final RenditionRepository renditionRepository;
    private final VideoStateService videoStateService;
    private final StreamingConfig streamingConfig;

    @Transactional
    public void execute(TranscodeJobEntity job) {
        VideoEntity video = videoRepository.findById(job.getVideoId())
                .orElseThrow(() -> new RuntimeException("Vídeo não encontrado para job: " + job.getId()));

        job.setStatus(EnumJobStatus.PROCESSING);
        job.setStartedAt(new Date());
        job.setAttempts(job.getAttempts() + 1);
        transcodeJobRepository.save(job);

        videoStateService.toProcessing(video);
        videoRepository.save(video);

        try {
            var probe = mediaProbeGTW.probe(video.getSourceObjectKey());
            video.setDurationSeconds(probe.durationSeconds());

            List<TranscoderGTW.RenditionSpec> ladder = streamingConfig.parsedLadder().stream()
                    .filter(e -> resolveHeight(e.label()) <= probe.height())
                    .map(e -> new TranscoderGTW.RenditionSpec(e.label(), resolveHeight(e.label()), e.bitrateKbps()))
                    .toList();

            if (ladder.isEmpty()) {
                ladder = List.of(streamingConfig.parsedLadder().stream()
                        .map(e -> new TranscoderGTW.RenditionSpec(e.label(), resolveHeight(e.label()), e.bitrateKbps()))
                        .toList().get(0));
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
            renditionRepository.saveAll(renditions);

            videoStateService.toReady(video, renditions, result.dashManifestKey(), result.hlsManifestKey());
            videoRepository.save(video);

            job.setStatus(EnumJobStatus.DONE);
            job.setFinishedAt(new Date());
            transcodeJobRepository.save(job);

            log.info("Vídeo {} processado com sucesso ({} renditions)", video.getId(), renditions.size());

        } catch (Exception e) {
            log.error("Erro ao processar vídeo {}: {}", video.getId(), e.getMessage(), e);

            String errorMsg = "Falha na transcodificação: " + sanitize(e.getMessage());
            job.setStatus(EnumJobStatus.FAILED);
            job.setFinishedAt(new Date());
            job.setErrorMessage(errorMsg);
            transcodeJobRepository.save(job);

            videoStateService.toFailed(video, errorMsg);
            videoRepository.save(video);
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
