package com.example.app.core.domain.usecase.video;

import com.example.app.core.domain.factory.VideoFactory;
import com.example.app.core.dto.record.UploadResultRecord;
import com.example.app.core.exception.ValidatorException;
import com.example.app.core.gateway.storage.StorageGTW;
import com.example.app.core.repository.TranscodeJobRepository;
import com.example.app.core.repository.VideoRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

import java.io.InputStream;
import java.util.UUID;

@ApplicationScoped
@RequiredArgsConstructor
public class UploadVideoUC {

    private final StorageGTW storageGTW;
    private final VideoFactory videoFactory;
    private final VideoRepository videoRepository;
    private final TranscodeJobRepository transcodeJobRepository;

    @Transactional
    public UploadResultRecord execute(String originalFilename, InputStream fileStream, long fileSize, String contentType) {
        if (fileStream == null) {
            throw new ValidatorException("Arquivo é obrigatório");
        }
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new ValidatorException("Nome do arquivo é obrigatório");
        }
        if (contentType == null || !contentType.startsWith("video/")) {
            throw new ValidatorException("O arquivo enviado não é um vídeo válido");
        }

        String sourceKey = "uploads/" + UUID.randomUUID() + "/" + originalFilename;
        storageGTW.put(sourceKey, fileStream, fileSize, contentType);

        var pair = videoFactory.create(originalFilename, sourceKey);
        var video = pair.video();
        videoRepository.save(video);

        var job = pair.job();
        job.setVideoId(video.getId());
        transcodeJobRepository.save(job);

        return new UploadResultRecord(video.getId(), video.getStatus());
    }
}
