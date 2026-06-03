package com.minimal.streaming.infra.service.storage;

import com.minimal.streaming.core.gateway.storage.StorageGTW;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

@DisplayName("LocalStorageService — contrato StorageGTW")
class LocalStorageServiceContractTest extends StorageGtwContractTest {

    @TempDir
    Path tempDir;

    private LocalStorageService service;

    @BeforeEach
    void setUp() {
        service = new LocalStorageService(new StubStreamingConfig(tempDir.toString()));
    }

    @Override
    protected StorageGTW gtw() {
        return service;
    }

    @Override
    protected Path tempDir() {
        return tempDir;
    }

    private record StubStreamingConfig(String storageRoot)
            implements com.minimal.streaming.infra.config.streaming.StreamingConfig {
        @Override
        public String ladder() { return "360p:800"; }
        @Override
        public int segmentDuration() { return 4; }
        @Override
        public int concurrency() { return 1; }
        @Override
        public String storageKind() { return "local"; }
    }
}
