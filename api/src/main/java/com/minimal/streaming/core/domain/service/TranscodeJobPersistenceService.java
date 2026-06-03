package com.minimal.streaming.core.domain.service;

import com.minimal.streaming.core.domain.entity.RenditionEntity;
import com.minimal.streaming.core.domain.entity.TranscodeJobEntity;
import com.minimal.streaming.core.domain.entity.VideoEntity;
import com.minimal.streaming.core.domain.enums.EnumJobStatus;
import com.minimal.streaming.core.repository.RenditionRepository;
import com.minimal.streaming.core.repository.TranscodeJobRepository;
import com.minimal.streaming.core.repository.VideoRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

import java.util.Date;
import java.util.List;
import java.util.UUID;

@ApplicationScoped
@RequiredArgsConstructor
public class TranscodeJobPersistenceService {

    private final VideoRepository videoRepository;
    private final TranscodeJobRepository transcodeJobRepository;
    private final RenditionRepository renditionRepository;

    @Transactional
    public VideoEntity markStarted(TranscodeJobEntity job) {
        VideoEntity video = videoRepository.findById(job.getVideoId())
                .orElseThrow(() -> new RuntimeException("Vídeo não encontrado para job: " + job.getId()));
        job.setStatus(EnumJobStatus.PROCESSING);
        job.setStartedAt(new Date());
        job.setAttempts(job.getAttempts() + 1);
        transcodeJobRepository.save(job);
        video.toProcessing(video);
        videoRepository.save(video);
        return video;
    }

    @Transactional
    public void markCompleted(UUID videoId, UUID jobId, int durationSeconds,
                              List<RenditionEntity> renditions, String dashKey, String hlsKey) {
        VideoEntity video = videoRepository.findById(videoId)
                .orElseThrow(() -> new RuntimeException("Vídeo não encontrado: " + videoId));
        TranscodeJobEntity job = transcodeJobRepository.findById(jobId)
                .orElseThrow(() -> new RuntimeException("Job não encontrado: " + jobId));
        video.setDurationSeconds(durationSeconds);
        renditionRepository.saveAll(renditions);
        video.toReady(video, renditions, dashKey, hlsKey);
        videoRepository.save(video);
        job.setStatus(EnumJobStatus.DONE);
        job.setFinishedAt(new Date());
        transcodeJobRepository.save(job);
    }

    @Transactional
    public void markFailed(UUID videoId, UUID jobId, String errorMsg) {
        TranscodeJobEntity job = transcodeJobRepository.findById(jobId)
                .orElseThrow(() -> new RuntimeException("Job não encontrado: " + jobId));
        job.setStatus(EnumJobStatus.FAILED);
        job.setFinishedAt(new Date());
        job.setErrorMessage(errorMsg);
        transcodeJobRepository.save(job);
        videoRepository.findById(videoId).ifPresent(video -> {
            video.toFailed(video, errorMsg);
            videoRepository.save(video);
        });
    }
}
