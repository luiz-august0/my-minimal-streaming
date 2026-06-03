package com.minimal.streaming.infra.service.storage.drive;

import com.google.api.client.googleapis.json.GoogleJsonResponseException;
import com.google.api.services.drive.Drive;
import com.minimal.streaming.core.exception.BusinessException;
import io.quarkus.arc.lookup.LookupIfProperty;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

@Slf4j
@ApplicationScoped
@RequiredArgsConstructor
@LookupIfProperty(name = "app.streaming.storage.kind", stringValue = "drive")
public class DriveDownloader {

    private final DriveClientFactory clientFactory;

    public InputStream downloadStream(String key, String fileId) {
        Drive drive = clientFactory.getDrive();
        try {
            Drive.Files.Get request = drive.files().get(fileId);
            return request.executeMediaAsInputStream();
        } catch (GoogleJsonResponseException e) {
            throw mapException(e, key);
        } catch (IOException e) {
            throw new RuntimeException("Erro de I/O no download: " + e.getMessage());
        }
    }

    public InputStream downloadRange(String key, String fileId, long start, long end) {
        Drive drive = clientFactory.getDrive();
        try {
            Drive.Files.Get request = drive.files().get(fileId);
            request.getRequestHeaders().setRange("bytes=" + start + "-" + end);
            return request.executeMedia().getContent();
        } catch (GoogleJsonResponseException e) {
            throw mapException(e, key);
        } catch (IOException e) {
            throw new RuntimeException("Erro de I/O no range download: " + e.getMessage());
        }
    }

    public void downloadTo(String key, String fileId, OutputStream out) {
        Drive drive = clientFactory.getDrive();
        try {
            drive.files().get(fileId).executeMediaAndDownloadTo(out);
        } catch (GoogleJsonResponseException e) {
            throw mapException(e, key);
        } catch (IOException e) {
            throw new RuntimeException("Erro de I/O ao materializar arquivo: " + e.getMessage());
        }
    }

    private RuntimeException mapException(GoogleJsonResponseException e, String key) {
        int status = e.getStatusCode();
        if (status == 404) return new BusinessException("Recurso não encontrado: " + key);
        if (status == 401 || status == 403) return new BusinessException("Falha de autenticação no Google Drive");
        return new RuntimeException("Erro no Google Drive (HTTP " + status + "): " + e.getMessage());
    }
}
