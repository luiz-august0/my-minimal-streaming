package com.example.app.infra.service.media;

import com.example.app.core.exception.BusinessException;
import com.example.app.core.gateway.media.MediaProbeGTW;
import com.example.app.core.gateway.storage.StorageGTW;
import com.example.app.infra.config.streaming.StreamingConfig;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.nio.file.*;

@Slf4j
@ApplicationScoped
@RequiredArgsConstructor
public class FfprobeMediaProbeService implements MediaProbeGTW {

    private final StorageGTW storageGTW;
    private final StreamingConfig streamingConfig;

    @Override
    public ProbeResult probe(String sourceKey) {
        Path sourcePath = Path.of(streamingConfig.storageRoot()).resolve(sourceKey).normalize();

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
        }
    }
}
