package com.minimal.streaming.core.domain.usecase.video;

import com.minimal.streaming.core.domain.enums.EnumVideoStatus;
import com.minimal.streaming.core.dto.record.MediaResourceRecord;
import com.minimal.streaming.core.exception.BusinessException;
import com.minimal.streaming.core.gateway.storage.StorageGTW;
import com.minimal.streaming.core.repository.VideoRepository;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;

import java.util.UUID;

@ApplicationScoped
public class GetMediaResourceUC {

    private final VideoRepository videoRepository;
    private StorageGTW storageGTW;

    private Instance<StorageGTW> storageGTWInstance;

    @Inject
    public GetMediaResourceUC(@Any Instance<StorageGTW> storageGTWInstance, VideoRepository videoRepository) {
        this.storageGTWInstance = storageGTWInstance;
        this.videoRepository = videoRepository;
    }

    public GetMediaResourceUC(VideoRepository videoRepository, StorageGTW storageGTW) {
        this.videoRepository = videoRepository;
        this.storageGTW = storageGTW;
    }

    @PostConstruct
    void init() {
        this.storageGTW = storageGTWInstance.get();
    }

    public MediaResourceRecord execute(UUID videoId, String resourceKey, String contentType) {
        var video = videoRepository.findById(videoId)
                .orElseThrow(() -> new BusinessException("Vídeo não encontrado: " + videoId));

        if (video.getStatus() != EnumVideoStatus.READY) {
            throw new BusinessException("Vídeo ainda não está disponível para reprodução (status: " + video.getStatus() + ")");
        }

        if (!storageGTW.exists(resourceKey)) {
            throw new BusinessException("Recurso de mídia não encontrado: " + resourceKey);
        }

        long size = storageGTW.size(resourceKey);
        return new MediaResourceRecord(storageGTW.get(resourceKey), contentType, size);
    }

    public MediaResourceRecord executeRange(UUID videoId, String resourceKey, String contentType, long start, long end) {
        var video = videoRepository.findById(videoId)
                .orElseThrow(() -> new BusinessException("Vídeo não encontrado: " + videoId));

        if (video.getStatus() != EnumVideoStatus.READY) {
            throw new BusinessException("Vídeo ainda não está disponível para reprodução");
        }

        var stream = storageGTW.openRange(resourceKey, start, end);
        return new MediaResourceRecord(stream, contentType, end - start + 1);
    }

}
