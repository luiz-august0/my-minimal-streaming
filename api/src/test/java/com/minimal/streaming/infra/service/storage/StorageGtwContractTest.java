package com.minimal.streaming.infra.service.storage;

import com.minimal.streaming.core.gateway.storage.StorageGTW;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Abstract contract test for StorageGTW implementations.
 * Subclasses supply an instance via {@link #gtw()} and a temp dir via {@link #tempDir()}.
 */
public abstract class StorageGtwContractTest {

    protected abstract StorageGTW gtw();

    protected abstract Path tempDir();

    @Test
    @DisplayName("put e get devem fazer round-trip correto")
    void putAndGetRoundTrip() throws Exception {
        byte[] content = "hello storage".getBytes(StandardCharsets.UTF_8);
        gtw().put("test/file.txt", stream(content), content.length, "text/plain");

        assertTrue(gtw().exists("test/file.txt"));
        assertThat(gtw().get("test/file.txt").readAllBytes()).isEqualTo(content);
    }

    @Test
    @DisplayName("openRange deve retornar exatamente os bytes solicitados")
    void rangeReadReturnsExactBytes() throws Exception {
        byte[] content = "abcdefghij".getBytes(StandardCharsets.UTF_8);
        gtw().put("test/range.txt", stream(content), content.length, "text/plain");

        byte[] range = gtw().openRange("test/range.txt", 2, 5).readAllBytes();
        assertThat(range).isEqualTo("cdef".getBytes(StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("exists deve retornar false para chave desconhecida")
    void existsReturnsFalseForUnknownKey() {
        assertThat(gtw().exists("key/que/nao/existe.bin")).isFalse();
    }

    @Test
    @DisplayName("putDirectory deve fazer upload recursivo")
    void putDirectoryUploadsRecursively() throws Exception {
        Path dir = tempDir().resolve("upload-dir");
        Files.createDirectories(dir.resolve("sub"));
        Files.writeString(dir.resolve("a.txt"), "aaa");
        Files.writeString(dir.resolve("sub/b.txt"), "bbb");

        gtw().putDirectory("prefix", dir);

        assertThat(gtw().exists("prefix/a.txt")).isTrue();
        assertThat(gtw().exists("prefix/sub/b.txt")).isTrue();
        assertThat(gtw().get("prefix/a.txt").readAllBytes())
                .isEqualTo("aaa".getBytes(StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("materializeLocal deve retornar path legível")
    void materializeLocalReturnsReadablePath() throws Exception {
        byte[] content = "materialized".getBytes(StandardCharsets.UTF_8);
        gtw().put("test/mat.txt", stream(content), content.length, "text/plain");

        Path local = gtw().materializeLocal("test/mat.txt");
        assertThat(Files.readAllBytes(local)).isEqualTo(content);
    }

    @Test
    @DisplayName("segunda put na mesma chave deve sobrescrever o conteúdo")
    void overwriteUpdatesSameKey() throws Exception {
        byte[] v1 = "versao1".getBytes(StandardCharsets.UTF_8);
        byte[] v2 = "versao2".getBytes(StandardCharsets.UTF_8);
        gtw().put("test/over.txt", stream(v1), v1.length, "text/plain");
        gtw().put("test/over.txt", stream(v2), v2.length, "text/plain");

        assertThat(gtw().get("test/over.txt").readAllBytes()).isEqualTo(v2);
    }

    private InputStream stream(byte[] data) {
        return new ByteArrayInputStream(data);
    }
}
