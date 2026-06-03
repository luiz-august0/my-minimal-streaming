package com.minimal.streaming.integration;

import com.minimal.streaming.core.gateway.storage.StorageGTW;
import com.minimal.streaming.infra.annotation.Qualifier;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

@QuarkusTest
@Tag("drive")
@DisplayName("GoogleDriveStorageService — integração com Drive real")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class GoogleDriveStorageServiceIT {

    @Inject
    @Qualifier("drive")
    StorageGTW storageGTW;

    private String itPrefix;

    @BeforeAll
    void checkCredentials() {
        assumeTrue(System.getenv("APP_DRIVE_CLIENT_ID") != null,
                "APP_DRIVE_CLIENT_ID ausente — testes @Tag(\"drive\") ignorados");
    }

    @BeforeEach
    void setUp() {
        itPrefix = "IT-" + java.util.UUID.randomUUID() + "/test";
    }

    @AfterEach
    void tearDown() {
        // IT folder cleanup is best-effort; use a scheduled reconciler for full cleanup
    }

    @Test
    @DisplayName("put e get devem fazer round-trip correto no Drive")
    void putAndGetRoundTrip() throws Exception {
        byte[] content = "drive round-trip".getBytes(StandardCharsets.UTF_8);
        String key = itPrefix + "/roundtrip.txt";
        storageGTW.put(key, stream(content), content.length, "text/plain");

        assertThat(storageGTW.exists(key)).isTrue();
        assertThat(storageGTW.get(key).readAllBytes()).isEqualTo(content);
    }

    @Test
    @DisplayName("openRange deve retornar bytes exatos do Drive")
    void rangeReadReturnsExactBytes() throws Exception {
        byte[] content = "abcdefghij".getBytes(StandardCharsets.UTF_8);
        String key = itPrefix + "/range.txt";
        storageGTW.put(key, stream(content), content.length, "text/plain");

        byte[] range = storageGTW.openRange(key, 2, 5).readAllBytes();
        assertThat(range).isEqualTo("cdef".getBytes(StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("exists deve retornar false para chave inexistente")
    void existsReturnsFalseForUnknownKey() {
        assertThat(storageGTW.exists("drive-it/key/inexistente.bin")).isFalse();
    }

    @Test
    @DisplayName("putDirectory deve fazer upload recursivo no Drive")
    void putDirectoryUploadsRecursively() throws Exception {
        Path dir = Files.createTempDirectory("drive-it-dir");
        try {
            Files.createDirectories(dir.resolve("sub"));
            Files.writeString(dir.resolve("a.txt"), "aaa");
            Files.writeString(dir.resolve("sub/b.txt"), "bbb");

            storageGTW.putDirectory(itPrefix + "/dir", dir);

            assertThat(storageGTW.exists(itPrefix + "/dir/a.txt")).isTrue();
            assertThat(storageGTW.exists(itPrefix + "/dir/sub/b.txt")).isTrue();
        } finally {
            deleteDir(dir);
        }
    }

    @Test
    @DisplayName("materializeLocal deve retornar arquivo legível")
    void materializeLocalReturnsReadablePath() throws Exception {
        byte[] content = "materialize-drive".getBytes(StandardCharsets.UTF_8);
        String key = itPrefix + "/mat.txt";
        storageGTW.put(key, stream(content), content.length, "text/plain");

        Path local = storageGTW.materializeLocal(key);
        try {
            assertThat(Files.readAllBytes(local)).isEqualTo(content);
        } finally {
            Files.deleteIfExists(local);
        }
    }

    @Test
    @DisplayName("segunda put na mesma chave deve sobrescrever no Drive")
    void overwriteUpdatesSameKey() throws Exception {
        byte[] v1 = "v1".getBytes(StandardCharsets.UTF_8);
        byte[] v2 = "v2".getBytes(StandardCharsets.UTF_8);
        String key = itPrefix + "/over.txt";
        storageGTW.put(key, stream(v1), v1.length, "text/plain");
        storageGTW.put(key, stream(v2), v2.length, "text/plain");

        assertThat(storageGTW.get(key).readAllBytes()).isEqualTo(v2);
    }

    private InputStream stream(byte[] data) {
        return new ByteArrayInputStream(data);
    }

    private void deleteDir(Path dir) throws IOException {
        if (!Files.exists(dir)) return;
        Files.walk(dir)
                .sorted(java.util.Comparator.reverseOrder())
                .forEach(p -> {
                    try {
                        Files.deleteIfExists(p);
                    } catch (IOException ignored) {
                    }
                });
    }
}
