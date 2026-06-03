package com.minimal.streaming.infra.service.storage;

import com.minimal.streaming.core.exception.BusinessException;
import com.minimal.streaming.core.gateway.storage.StorageGTW;

import java.io.*;
import java.nio.file.*;
import java.util.HashMap;
import java.util.Map;

/**
 * In-memory StorageGTW for use case unit tests — no filesystem or Drive credentials required.
 */
public class FakeStorageService implements StorageGTW {

    private final Map<String, byte[]> store = new HashMap<>();

    @Override
    public void put(String key, InputStream data, long size, String contentType) {
        try {
            store.put(key, data.readAllBytes());
        } catch (IOException e) {
            throw new BusinessException("FakeStorageService.put falhou: " + e.getMessage());
        }
    }

    @Override
    public InputStream get(String key) {
        byte[] data = store.get(key);
        if (data == null) throw new BusinessException("Recurso não encontrado no storage: " + key);
        return new ByteArrayInputStream(data);
    }

    @Override
    public InputStream openRange(String key, long start, long end) {
        byte[] data = store.get(key);
        if (data == null) throw new BusinessException("Recurso não encontrado no storage: " + key);
        int from = (int) start;
        int len = (int) (end - start + 1);
        return new ByteArrayInputStream(data, from, len);
    }

    @Override
    public boolean exists(String key) {
        return store.containsKey(key);
    }

    @Override
    public long size(String key) {
        byte[] data = store.get(key);
        if (data == null) throw new BusinessException("Recurso não encontrado no storage: " + key);
        return data.length;
    }

    @Override
    public Path materializeLocal(String key) {
        byte[] data = store.get(key);
        if (data == null) throw new BusinessException("Recurso não encontrado no storage: " + key);
        try {
            Path tmp = Files.createTempFile("fake-", "-" + key.replaceAll("[/\\\\]", "_"));
            Files.write(tmp, data);
            return tmp;
        } catch (IOException e) {
            throw new BusinessException("Erro ao materializar arquivo: " + e.getMessage());
        }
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
                            put(key, in, Files.size(file), null);
                        } catch (IOException e) {
                            throw new BusinessException("Erro no FakeStorageService.putDirectory: " + e.getMessage());
                        }
                    });
        } catch (IOException e) {
            throw new BusinessException("Erro ao percorrer diretório: " + e.getMessage());
        }
    }

    public void clear() {
        store.clear();
    }

    public Map<String, byte[]> getStore() {
        return store;
    }
}
