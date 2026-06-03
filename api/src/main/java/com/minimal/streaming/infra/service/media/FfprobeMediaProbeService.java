package com.minimal.streaming.infra.service.media;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.minimal.streaming.core.exception.BusinessException;
import com.minimal.streaming.core.gateway.media.MediaProbeGTW;
import com.minimal.streaming.core.gateway.storage.StorageGTW;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.nio.file.Files;
import java.nio.file.Path;

@Slf4j
@ApplicationScoped
public class FfprobeMediaProbeService implements MediaProbeGTW {

    private StorageGTW storageGTW;

    private Instance<StorageGTW> storageGTWInstance;

    @Inject
    public FfprobeMediaProbeService(@Any Instance<StorageGTW> storageGTWInstance) {
        this.storageGTWInstance = storageGTWInstance;
    }

    public FfprobeMediaProbeService(StorageGTW storageGTW) {
        this.storageGTW = storageGTW;
    }

    @PostConstruct
    void init() {
        this.storageGTW = storageGTWInstance.get();
    }

    @Override
    public ProbeResult probe(String sourceKey) {
        Path sourcePath = storageGTW.materializeLocal(sourceKey);
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    "ffprobe", "-v", "quiet",
                    "-print_format", "json",
                    "-show_streams",
                    sourcePath.toString()
            );
            pb.redirectErrorStream(true);
            Process process = pb.start();

            String output = new String(process.getInputStream().readAllBytes());
            int exit = process.waitFor();

            if (exit != 0) {
                throw new BusinessException("ffprobe falhou (código " + exit + "). Arquivo inválido ou corrompido.");
            }

            JsonObject root = JsonParser.parseString(output).getAsJsonObject();
            var streams = root.getAsJsonArray("streams");

            int width = 0, height = 0, duration = 0;
            for (var elem : streams) {
                var stream = elem.getAsJsonObject();
                if ("video".equals(stream.get("codec_type").getAsString())) {
                    width = stream.get("width").getAsInt();
                    height = stream.get("height").getAsInt();
                    if (stream.has("duration")) {
                        duration = (int) Math.round(stream.get("duration").getAsDouble());
                    }
                    break;
                }
            }

            if (width == 0 || height == 0) {
                throw new BusinessException("Arquivo enviado não contém stream de vídeo válido.");
            }

            return new ProbeResult(width, height, duration);

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("Erro ao inspecionar arquivo: " + e.getMessage());
        } finally {
            try {
                Files.deleteIfExists(sourcePath);
            } catch (Exception ignored) {
            }
        }
    }
}
