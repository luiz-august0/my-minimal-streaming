package com.minimal.streaming.infra.service.storage.drive;

import com.google.api.client.googleapis.json.GoogleJsonResponseException;
import com.google.api.client.googleapis.media.MediaHttpUploader;
import com.google.api.client.http.InputStreamContent;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.model.File;
import com.minimal.streaming.infra.config.storage.StorageConfig;
import io.quarkus.arc.lookup.LookupIfProperty;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

@Slf4j
@ApplicationScoped
@RequiredArgsConstructor
@LookupIfProperty(name = "app.streaming.storage.kind", stringValue = "drive")
public class DriveUploader {

    private final DriveClientFactory clientFactory;
    private final StorageConfig storageConfig;

    public String upload(String key, String parentFolderId, InputStream data, long size, String contentType) {
        Drive drive = clientFactory.getDrive();
        String fileName = fileName(key);
        InputStreamContent media = new InputStreamContent(contentType, data);
        media.setLength(size);

        File metadata = new File()
                .setName(fileName)
                .setParents(List.of(parentFolderId))
                .setAppProperties(Map.of("objectKey", key));

        try {
            Drive.Files.Create request = drive.files().create(metadata, media)
                    .setFields("id");

            MediaHttpUploader uploader = request.getMediaHttpUploader();
            uploader.setDirectUploadEnabled(false);
            uploader.setChunkSize(storageConfig.drive().uploadChunkSize());
            uploader.setProgressListener(p -> log.debug("upload {} {}", key, p.getProgress()));

            File created = request.execute();
            log.debug("Arquivo criado no Drive: key={} fileId={}", key, created.getId());
            return created.getId();

        } catch (GoogleJsonResponseException e) {
            throw mapException(e, key);
        } catch (IOException e) {
            throw new RuntimeException("Erro de I/O no upload: " + e.getMessage());
        }
    }

    public String update(String key, String fileId, InputStream data, long size, String contentType) {
        Drive drive = clientFactory.getDrive();
        InputStreamContent media = new InputStreamContent(contentType, data);
        media.setLength(size);

        try {
            Drive.Files.Update request = drive.files().update(fileId, new File(), media)
                    .setFields("id");

            MediaHttpUploader uploader = request.getMediaHttpUploader();
            uploader.setDirectUploadEnabled(false);
            uploader.setChunkSize(storageConfig.drive().uploadChunkSize());

            File updated = request.execute();
            log.debug("Arquivo atualizado no Drive: key={} fileId={}", key, updated.getId());
            return updated.getId();

        } catch (GoogleJsonResponseException e) {
            throw mapException(e, key);
        } catch (IOException e) {
            throw new RuntimeException("Erro de I/O ao atualizar arquivo: " + e.getMessage());
        }
    }

    private RuntimeException mapException(GoogleJsonResponseException e, String key) {
        int status = e.getStatusCode();
        if (status == 404) return new RuntimeException("Recurso não encontrado: " + key);
        if (status == 401 || status == 403) return new RuntimeException("Falha de autenticação no Google Drive");
        return new RuntimeException("Erro no Google Drive (HTTP " + status + "): " + e.getMessage());
    }

    private String fileName(String key) {
        int lastSlash = key.lastIndexOf('/');
        return lastSlash >= 0 ? key.substring(lastSlash + 1) : key;
    }
}
