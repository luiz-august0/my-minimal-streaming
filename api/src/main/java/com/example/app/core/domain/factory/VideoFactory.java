package com.example.app.core.domain.factory;

import com.example.app.core.domain.entity.TranscodeJobEntity;
import com.example.app.core.domain.entity.VideoEntity;
import com.example.app.core.domain.enums.EnumJobStatus;
import com.example.app.core.domain.enums.EnumVideoStatus;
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
}
