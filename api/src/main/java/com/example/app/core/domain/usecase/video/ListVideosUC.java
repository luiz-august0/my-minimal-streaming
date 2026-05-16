package com.example.app.core.domain.usecase.video;

import com.example.app.core.dto.record.VideoListItemRecord;
import com.example.app.core.repository.VideoRepository;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;

import java.util.List;

@ApplicationScoped
@RequiredArgsConstructor
public class ListVideosUC {

    private final VideoRepository videoRepository;

    public List<VideoListItemRecord> execute() {
        return videoRepository.findAll().stream()
                .map(v -> new VideoListItemRecord(v.getId(), v.getTitle(), v.getStatus(), v.getCreatedAt()))
                .toList();
    }
}
