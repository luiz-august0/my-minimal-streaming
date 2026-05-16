package com.example.app.core.domain.service;

import com.example.app.core.domain.entity.RenditionEntity;
import com.example.app.core.domain.entity.VideoEntity;
import com.example.app.core.domain.enums.EnumVideoStatus;
import com.example.app.core.exception.BusinessException;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;

@ApplicationScoped
public class VideoStateService {

    public void toProcessing(VideoEntity video) {
        if (video.getStatus() != EnumVideoStatus.PENDING) {
            throw new BusinessException("Transição inválida: " + video.getStatus() + " → PROCESSING");
        }
        video.setStatus(EnumVideoStatus.PROCESSING);
    }

    public void toReady(VideoEntity video, List<RenditionEntity> renditions, String dashKey, String hlsKey) {
        if (video.getStatus() != EnumVideoStatus.PROCESSING) {
            throw new BusinessException("Transição inválida: " + video.getStatus() + " → READY");
        }
        if (renditions == null || renditions.isEmpty()) {
            throw new BusinessException("Vídeo não pode ser marcado como READY sem renditions");
        }
        if (dashKey == null || dashKey.isBlank() || hlsKey == null || hlsKey.isBlank()) {
            throw new BusinessException("Vídeo não pode ser marcado como READY sem manifestos");
        }
        video.setStatus(EnumVideoStatus.READY);
        video.setDashManifestKey(dashKey);
        video.setHlsManifestKey(hlsKey);
    }

    public void toFailed(VideoEntity video, String errorMessage) {
        if (video.getStatus() != EnumVideoStatus.PROCESSING) {
            throw new BusinessException("Transição inválida: " + video.getStatus() + " → FAILED");
        }
        if (errorMessage == null || errorMessage.isBlank()) {
            throw new BusinessException("Mensagem de erro obrigatória para status FAILED");
        }
        video.setStatus(EnumVideoStatus.FAILED);
        video.setErrorMessage(errorMessage);
    }

    public void recoverToProcessing(VideoEntity video) {
        if (video.getStatus() != EnumVideoStatus.PROCESSING) {
            throw new BusinessException("Recuperação inválida: vídeo não está em PROCESSING");
        }
        video.setStatus(EnumVideoStatus.PENDING);
    }
}
