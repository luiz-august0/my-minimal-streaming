package com.minimal.streaming.infra.service.storage;

import com.google.api.services.drive.model.File;
import com.minimal.streaming.core.domain.entity.DriveObjectMappingEntity;
import com.minimal.streaming.core.exception.BusinessException;
import com.minimal.streaming.core.gateway.storage.StorageGTW;
import com.minimal.streaming.core.repository.DriveObjectMappingRepository;
import com.minimal.streaming.infra.annotation.Qualifier;
import com.minimal.streaming.infra.config.storage.StorageConfig;
import com.minimal.streaming.infra.service.storage.drive.DriveClientFactory;
import com.minimal.streaming.infra.service.storage.drive.DriveDownloader;
import com.minimal.streaming.infra.service.storage.drive.DriveFolderResolver;
import com.minimal.streaming.infra.service.storage.drive.DriveUploader;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.quarkus.arc.lookup.LookupIfProperty;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Slf4j
@ApplicationScoped
@RequiredArgsConstructor
@LookupIfProperty(name = "app.streaming.storage.kind", stringValue = "drive")
@Qualifier("drive")
public class GoogleDriveStorageService implements StorageGTW {

    private final DriveClientFactory clientFactory;
    private final DriveFolderResolver folderResolver;
    private final DriveUploader uploader;
    private final DriveDownloader downloader;
    private final DriveObjectMappingRepository mappingRepository;
    private final StorageConfig storageConfig;
    private final MeterRegistry meterRegistry;

    private record CacheEntry(byte[] data, long expiresAt) {
    }

    private final ConcurrentHashMap<String, CacheEntry> manifestCache = new ConcurrentHashMap<>();

    @Override
    @Transactional
    public void put(String key, InputStream data, long size, String contentType) {
        validateKey(key);
        long start = System.currentTimeMillis();
        try {
            String parentFolderId = folderResolver.resolveParentFolderForKey(key);
            boolean exists = mappingRepository.existsByObjectKey(key);

            String fileId;
            if (exists) {
                DriveObjectMappingEntity mapping = mappingRepository.findByObjectKey(key).orElseThrow();
                fileId = uploader.update(key, mapping.getDriveFileId(), data, size, contentType);
                mapping.setDriveFileId(fileId);
                mapping.setSizeBytes(size);
                mapping.setContentType(contentType);
                mappingRepository.save(mapping);
            } else {
                fileId = uploader.upload(key, parentFolderId, data, size, contentType);
                mappingRepository.save(new DriveObjectMappingEntity(key, fileId, parentFolderId, size, contentType));
            }

            manifestCache.remove(key);
            long elapsed = System.currentTimeMillis() - start;
            log.info("storage.put key={} size={} fileId={} durationMs={}", key, size, fileId, elapsed);
            operationTimer("put").record(elapsed, TimeUnit.MILLISECONDS);
            uploadBytesCounter().increment(size);

        } catch (BusinessException e) {
            errorCounter(key).increment();
            throw e;
        }
    }

    @Override
    public InputStream get(String key) {
        validateKey(key);
        long start = System.currentTimeMillis();
        try {
            if (isManifestKey(key)) {
                return getCachedOrDownload(key);
            }
            String fileId = requireFileId(key);
            InputStream stream = downloader.downloadStream(key, fileId);
            operationTimer("get").record(System.currentTimeMillis() - start, TimeUnit.MILLISECONDS);
            return stream;
        } catch (BusinessException e) {
            errorCounter(key).increment();
            throw e;
        }
    }

    @Override
    public InputStream openRange(String key, long rangeStart, long rangeEnd) {
        validateKey(key);
        long start = System.currentTimeMillis();
        try {
            String fileId = requireFileId(key);
            InputStream stream = downloader.downloadRange(key, fileId, rangeStart, rangeEnd);
            operationTimer("range").record(System.currentTimeMillis() - start, TimeUnit.MILLISECONDS);
            return stream;
        } catch (BusinessException e) {
            errorCounter(key).increment();
            throw e;
        }
    }

    @Override
    public boolean exists(String key) {
        boolean exists = mappingRepository.existsByObjectKey(key);
        if (exists && storageConfig.drive().strictExists()) {
            exists = verifyNotTrashedInDrive(key);
        }
        return exists;
    }

    @Override
    public long size(String key) {
        return mappingRepository.findByObjectKey(key)
                .map(DriveObjectMappingEntity::getSizeBytes)
                .orElseThrow(() -> new BusinessException("Recurso não encontrado: " + key));
    }

    @Override
    public Path materializeLocal(String key) {
        validateKey(key);
        long start = System.currentTimeMillis();
        try {
            String fileId = requireFileId(key);
            Path tmp = Files.createTempFile("drive-", "-" + fileName(key));
            try (OutputStream out = Files.newOutputStream(tmp)) {
                downloader.downloadTo(key, fileId, out);
            }
            operationTimer("materialize").record(System.currentTimeMillis() - start, TimeUnit.MILLISECONDS);
            downloadBytesCounter().increment(Files.size(tmp));
            return tmp;
        } catch (IOException e) {
            throw new RuntimeException("Erro ao materializar arquivo local: " + e.getMessage());
        }
    }

    @Override
    public void putDirectory(String keyPrefix, Path localRoot) {
        validateKey(keyPrefix);
        long start = System.currentTimeMillis();
        try {
            Files.walk(localRoot)
                    .filter(Files::isRegularFile)
                    .forEach(file -> {
                        String relativePath = localRoot.relativize(file).toString();
                        String key = keyPrefix + "/" + relativePath;
                        try (InputStream in = Files.newInputStream(file)) {
                            put(key, in, Files.size(file), Files.probeContentType(file));
                        } catch (IOException e) {
                            throw new RuntimeException("Erro ao fazer upload do diretório: " + e.getMessage());
                        }
                    });
            operationTimer("put_dir").record(System.currentTimeMillis() - start, TimeUnit.MILLISECONDS);
        } catch (IOException e) {
            throw new RuntimeException("Erro ao percorrer diretório: " + e.getMessage());
        }
    }

    private InputStream getCachedOrDownload(String key) {
        CacheEntry entry = manifestCache.get(key);
        if (entry != null && entry.expiresAt() > System.currentTimeMillis()) {
            return new ByteArrayInputStream(entry.data());
        }
        String fileId = requireFileId(key);
        try {
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            downloader.downloadTo(key, fileId, buf);
            byte[] data = buf.toByteArray();
            long ttlMs = storageConfig.drive().manifestCacheTtlSeconds() * 1000L;
            manifestCache.put(key, new CacheEntry(data, System.currentTimeMillis() + ttlMs));
            return new ByteArrayInputStream(data);
        } catch (Exception e) {
            throw new RuntimeException("Erro ao carregar manifesto do Drive: " + e.getMessage());
        }
    }

    private boolean verifyNotTrashedInDrive(String key) {
        try {
            String fileId = mappingRepository.findByObjectKey(key)
                    .map(DriveObjectMappingEntity::getDriveFileId)
                    .orElse(null);
            if (fileId == null) return false;
            File meta = clientFactory.getDrive().files().get(fileId)
                    .setFields("id, trashed")
                    .execute();
            return !Boolean.TRUE.equals(meta.getTrashed());
        } catch (Exception e) {
            log.warn("Falha ao verificar existência estrita no Drive para key={}: {}", key, e.getMessage());
            return false;
        }
    }

    private String requireFileId(String key) {
        return mappingRepository.findByObjectKey(key)
                .map(DriveObjectMappingEntity::getDriveFileId)
                .orElseThrow(() -> new BusinessException("Recurso não encontrado: " + key));
    }

    private void validateKey(String key) {
        if (key == null || key.isBlank()) {
            throw new BusinessException("Chave de storage inválida: nula ou vazia");
        }
        Path normalized = Path.of(key).normalize();
        String normalizedStr = normalized.toString();
        if (normalizedStr.startsWith("..") || normalizedStr.contains("../") || key.contains("..")) {
            throw new BusinessException("Chave de storage inválida: path traversal detectado");
        }
    }

    private boolean isManifestKey(String key) {
        return key.endsWith(".mpd") || key.endsWith(".m3u8");
    }

    private String fileName(String key) {
        int lastSlash = key.lastIndexOf('/');
        return lastSlash >= 0 ? key.substring(lastSlash + 1) : key;
    }

    private Timer operationTimer(String op) {
        return Timer.builder("storage_operation_seconds")
                .tag("op", op)
                .tag("backend", "drive")
                .register(meterRegistry);
    }

    private Counter errorCounter(String key) {
        return Counter.builder("storage_drive_api_errors_total")
                .tag("key", key)
                .register(meterRegistry);
    }

    private Counter uploadBytesCounter() {
        return Counter.builder("storage_drive_upload_bytes_total")
                .register(meterRegistry);
    }

    private Counter downloadBytesCounter() {
        return Counter.builder("storage_drive_download_bytes_total")
                .register(meterRegistry);
    }
}
