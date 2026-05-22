package com.minimal.streaming.core.domain.usecase.video;

import com.minimal.streaming.core.dto.record.VideoListItemRecord;
import com.minimal.streaming.core.repository.VideoRepository;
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
