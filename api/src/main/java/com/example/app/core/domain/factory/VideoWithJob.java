package com.example.app.core.domain.factory;

import com.example.app.core.domain.entity.TranscodeJobEntity;
import com.example.app.core.domain.entity.VideoEntity;

public record VideoWithJob(VideoEntity video, TranscodeJobEntity job) {}
