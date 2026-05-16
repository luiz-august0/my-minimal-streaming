package com.example.app.core.domain.usecase.video;

import com.example.app.core.domain.enums.EnumVideoStatus;
import com.example.app.core.dto.record.RenditionRecord;
import com.example.app.core.dto.record.VideoRecord;
import com.example.app.core.exception.BusinessException;
import com.example.app.core.repository.RenditionRepository;
import com.example.app.core.repository.VideoRepository;
import com.example.app.infra.constants.PrefixPathConstant;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.List;
import java.util.UUID;

@ApplicationScoped
@RequiredArgsConstructor
public class GetVideoUC {

    private final VideoRepository videoRepository;
    private final RenditionRepository renditionRepository;

    @ConfigProperty(name = "app.url", defaultValue = "http://localhost:8081")
    String appUrl;

    public VideoRecord execute(UUID id) {
        var video = videoRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Vídeo não encontrado: " + id));

        List<RenditionRecord> renditions = renditionRepository.findByVideoId(id).stream()
                .map(r -> new RenditionRecord(r.getLabel(), r.getWidth(), r.getHeight(), r.getVideoBitrateKbps()))
                .toList();

        String dashUrl = null;
        String hlsUrl = null;
        if (video.getStatus() == EnumVideoStatus.READY) {
            String base = appUrl + PrefixPathConstant.PREFIX_PATH + "/videos/" + id;
            dashUrl = base + "/manifest.mpd";
            hlsUrl = base + "/master.m3u8";
        }

        return new VideoRecord(
                video.getId(),
                video.getTitle(),
                video.getStatus(),
                video.getErrorMessage(),
                video.getDurationSeconds(),
                renditions,
                dashUrl,
                hlsUrl
        );
    }
}
