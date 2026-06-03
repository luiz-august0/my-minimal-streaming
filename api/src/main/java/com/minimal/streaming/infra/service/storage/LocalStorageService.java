package com.minimal.streaming.infra.service.storage;

import com.minimal.streaming.core.exception.BusinessException;
import com.minimal.streaming.core.gateway.storage.StorageGTW;
import com.minimal.streaming.infra.annotation.Qualifier;
import com.minimal.streaming.infra.config.streaming.StreamingConfig;
import io.quarkus.arc.lookup.LookupIfProperty;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

@Slf4j
@ApplicationScoped
@RequiredArgsConstructor
@LookupIfProperty(name = "app.streaming.storage.kind", stringValue = "local", lookupIfMissing = true)
@Qualifier("local")
public class LocalStorageService implements StorageGTW {

    private final StreamingConfig streamingConfig;

    private Path resolve(String key) {
        return Path.of(streamingConfig.storageRoot()).resolve(key).normalize();
    }

    @Override
    public void put(String key, InputStream data, long size, String contentType) {
        Path target = resolve(key);
        try {
            Files.createDirectories(target.getParent());
            Files.copy(data, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new BusinessException("Erro ao salvar arquivo no storage: " + e.getMessage());
        }
    }

    @Override
    public InputStream get(String key) {
        Path path = resolve(key);
        try {
            return Files.newInputStream(path);
        } catch (IOException e) {
            throw new BusinessException("Recurso não encontrado no storage: " + key);
        }
    }

    @Override
    public InputStream openRange(String key, long start, long end) {
        Path path = resolve(key);
        try {
            RandomAccessFile raf = new RandomAccessFile(path.toFile(), "r");
            raf.seek(start);
            long length = end - start + 1;
            byte[] buffer = new byte[(int) length];
            raf.readFully(buffer);
            raf.close();
            return new ByteArrayInputStream(buffer);
        } catch (IOException e) {
            throw new BusinessException("Erro ao ler intervalo do storage: " + key);
        }
    }

    @Override
    public boolean exists(String key) {
        return Files.exists(resolve(key));
    }

    @Override
    public long size(String key) {
        try {
            return Files.size(resolve(key));
        } catch (IOException e) {
            throw new BusinessException("Erro ao obter tamanho do arquivo: " + key);
        }
    }

    @Override
    public Path materializeLocal(String key) {
        return resolve(key);
    }

    @Override
    public void putDirectory(String keyPrefix, Path localRoot) {
        try {
            Files.walk(localRoot)
                    .filter(Files::isRegularFile)
                    .forEach(file -> {
                        String relativePath = localRoot.relativize(file).toString();
                        String key = keyPrefix + "/" + relativePath;
                        try (InputStream in = Files.newInputStream(file)) {
                            put(key, in, Files.size(file), Files.probeContentType(file));
                        } catch (IOException e) {
                            throw new BusinessException("Erro ao fazer upload do diretório: " + e.getMessage());
                        }
                    });
        } catch (IOException e) {
            throw new BusinessException("Erro ao percorrer diretório local: " + e.getMessage());
        }
    }
}
