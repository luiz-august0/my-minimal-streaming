package com.minimal.streaming.core.domain.factory;

import com.minimal.streaming.core.domain.entity.TranscodeJobEntity;
import com.minimal.streaming.core.domain.entity.VideoEntity;
import com.minimal.streaming.core.domain.enums.EnumJobStatus;
import com.minimal.streaming.core.domain.enums.EnumVideoStatus;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class VideoFactory {

    public VideoWithJob create(String title, String sourceObjectKey) {
        var video = new VideoEntity();
        video.setTitle(title);
        video.setStatus(EnumVideoStatus.PENDING);
        video.setSourceObjectKey(sourceObjectKey);

        var job = new TranscodeJobEntity();
        job.setStatus(EnumJobStatus.PENDING);
        job.setAttempts(0);

        return new VideoWithJob(video, job);
    }

    public record VideoWithJob(VideoEntity video, TranscodeJobEntity job) {
    }
}
