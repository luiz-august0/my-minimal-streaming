package com.minimal.streaming.core.domain.entity;

import com.minimal.streaming.core.domain.entity.base.BaseEntity;
import com.minimal.streaming.core.domain.enums.EnumVideoStatus;
import com.minimal.streaming.core.exception.BusinessException;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@ToString(of = "id")
@Entity
@Table(name = "video")
public class VideoEntity extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "status", nullable = false)
    @Convert(converter = EnumVideoStatus.VideoStatusConverter.class)
    private EnumVideoStatus status;

    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "source_object_key", nullable = false)
    private String sourceObjectKey;

    @Column(name = "dash_manifest_key")
    private String dashManifestKey;

    @Column(name = "hls_manifest_key")
    private String hlsManifestKey;

    @Column(name = "duration_seconds")
    private Integer durationSeconds;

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

}
