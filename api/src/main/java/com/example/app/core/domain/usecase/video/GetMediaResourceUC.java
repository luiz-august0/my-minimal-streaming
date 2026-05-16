package com.example.app.core.domain.usecase.video;

import com.example.app.core.domain.enums.EnumVideoStatus;
import com.example.app.core.dto.record.MediaResourceRecord;
import com.example.app.core.exception.BusinessException;
import com.example.app.core.gateway.storage.StorageGTW;
import com.example.app.core.repository.VideoRepository;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@ApplicationScoped
@RequiredArgsConstructor
public class GetMediaResourceUC {

    private final VideoRepository videoRepository;
    private final StorageGTW storageGTW;

    public MediaResourceRecord execute(UUID videoId, String resourceKey, String contentType) {
        var video = videoRepository.findById(videoId)
                .orElseThrow(() -> new BusinessException("Vídeo não encontrado: " + videoId));

        if (video.getStatus() != EnumVideoStatus.READY) {
            throw new VideoNotReadyException("Vídeo ainda não está disponível para reprodução (status: " + video.getStatus() + ")");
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
            throw new VideoNotReadyException("Vídeo ainda não está disponível para reprodução");
        }

        var stream = storageGTW.openRange(resourceKey, start, end);
        return new MediaResourceRecord(stream, contentType, end - start + 1);
    }

    public static class VideoNotReadyException extends BusinessException {
        public VideoNotReadyException(String message) {
            super(message);
        }
    }
}
