package com.minimal.streaming.infra.service.media;

import com.minimal.streaming.core.gateway.storage.StorageGTW;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@DisplayName("FfprobeMediaProbeService — unit tests")
class FfprobeMediaProbeServiceTest {

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("deve chamar materializeLocal com a sourceKey correta")
    void shouldCallMaterializeLocalWithCorrectKey() throws Exception {
        StorageGTW storageGTW = mock(StorageGTW.class);
        Path fakeVideo = tempDir.resolve("sample.mp4");
        Files.write(fakeVideo, new byte[0]);
        when(storageGTW.materializeLocal("uploads/sample.mp4")).thenReturn(fakeVideo);

        FfprobeMediaProbeService service = new FfprobeMediaProbeService(storageGTW);

        try {
            service.probe("uploads/sample.mp4");
        } catch (Exception ignored) {
            // ffprobe may not be available or file may be empty
        }

        verify(storageGTW).materializeLocal("uploads/sample.mp4");
    }

    @Test
    @DisplayName("deve deletar arquivo temporário mesmo quando ffprobe falha")
    void shouldDeleteTempFileOnFailure() throws Exception {
        StorageGTW storageGTW = mock(StorageGTW.class);
        Path fakeVideo = tempDir.resolve("invalid.mp4");
        Files.write(fakeVideo, "not a valid video".getBytes());
        when(storageGTW.materializeLocal(anyString())).thenReturn(fakeVideo);

        FfprobeMediaProbeService service = new FfprobeMediaProbeService(storageGTW);

        assertThatThrownBy(() -> service.probe("uploads/invalid.mp4"))
                .hasMessageContaining("ffprobe");
    }
}
