package com.example.app.infra.scheduler;

import com.example.app.core.domain.entity.TranscodeJobEntity;
import com.example.app.core.domain.entity.VideoEntity;
import com.example.app.core.domain.enums.EnumJobStatus;
import com.example.app.core.domain.enums.EnumVideoStatus;
import com.example.app.core.domain.usecase.video.ProcessTranscodeJobUC;
import com.example.app.core.repository.TranscodeJobRepository;
import com.example.app.core.repository.VideoRepository;
import com.example.app.infra.config.streaming.StreamingConfig;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import io.quarkus.scheduler.Scheduled;

import java.util.List;
import java.util.concurrent.Semaphore;

@Slf4j
@ApplicationScoped
@RequiredArgsConstructor
public class TranscodeJobScheduler {

    private static final int MAX_ATTEMPTS = 3;

    private final TranscodeJobRepository transcodeJobRepository;
    private final VideoRepository videoRepository;
    private final ProcessTranscodeJobUC processTranscodeJobUC;
    private final StreamingConfig streamingConfig;

    private volatile Semaphore semaphore;

    @Transactional
    void onStart(@Observes StartupEvent event) {
        semaphore = new Semaphore(streamingConfig.concurrency());
        recoverOrphanJobs();
    }

    private void recoverOrphanJobs() {
        List<TranscodeJobEntity> orphans = transcodeJobRepository.findOrphanProcessing();
        for (TranscodeJobEntity job : orphans) {
            if (job.getAttempts() >= MAX_ATTEMPTS) {
                log.warn("Job {} excedeu tentativas — marcando como FAILED", job.getId());
                job.setStatus(EnumJobStatus.FAILED);
                job.setErrorMessage("Número máximo de tentativas excedido após restart");
                transcodeJobRepository.save(job);

                videoRepository.findById(job.getVideoId()).ifPresent(video -> {
                    if (video.getStatus() == EnumVideoStatus.PROCESSING) {
                        video.setStatus(EnumVideoStatus.FAILED);
                        video.setErrorMessage("Processamento falhou após múltiplos reinicios do servidor");
                        videoRepository.save(video);
                    }
                });
            } else {
                log.info("Recolocando job órfão {} em PENDING", job.getId());
                job.setStatus(EnumJobStatus.PENDING);
                job.setStartedAt(null);
                job.setFinishedAt(null);
                transcodeJobRepository.save(job);

                videoRepository.findById(job.getVideoId()).ifPresent(video -> {
                    if (video.getStatus() == EnumVideoStatus.PROCESSING) {
                        video.setStatus(EnumVideoStatus.PENDING);
                        videoRepository.save(video);
                    }
                });
            }
        }
    }

    @Scheduled(every = "10s")
    void poll() {
        if (semaphore == null) return;

        List<TranscodeJobEntity> pending = transcodeJobRepository.findByStatus(EnumJobStatus.PENDING);
        for (TranscodeJobEntity job : pending) {
            if (!semaphore.tryAcquire()) {
                break;
            }
            Thread.ofVirtual().start(() -> {
                try {
                    processTranscodeJobUC.execute(job);
                } catch (Exception e) {
                    log.error("Erro não tratado ao processar job {}: {}", job.getId(), e.getMessage(), e);
                } finally {
                    semaphore.release();
                }
            });
        }
    }
}
