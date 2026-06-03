package com.minimal.streaming.infra.service.media;

import com.minimal.streaming.core.exception.BusinessException;
import com.minimal.streaming.core.gateway.media.TranscoderGTW;
import com.minimal.streaming.core.gateway.storage.StorageGTW;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Slf4j
@ApplicationScoped
public class FfmpegTranscoderService implements TranscoderGTW {

    private StorageGTW storageGTW;

    private Instance<StorageGTW> storageGTWInstance;

    @Inject
    public FfmpegTranscoderService(@Any Instance<StorageGTW> storageGTWInstance) {
        this.storageGTWInstance = storageGTWInstance;
    }

    public FfmpegTranscoderService(StorageGTW storageGTW) {
        this.storageGTW = storageGTW;
    }

    @PostConstruct
    void init() {
        this.storageGTW = storageGTWInstance.get();
    }

    private boolean hasAudioStream(Path sourcePath) {
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    "ffprobe", "-v", "quiet",
                    "-select_streams", "a",
                    "-show_entries", "stream=codec_type",
                    "-print_format", "json",
                    sourcePath.toString()
            );
            pb.redirectErrorStream(true);
            Process p = pb.start();
            String out = new String(p.getInputStream().readAllBytes());
            p.waitFor();
            return out.contains("\"codec_type\"");
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public TranscodeResult transcode(UUID videoId, String sourceKey, List<RenditionSpec> ladder, int segmentDuration) {
        Path sourcePath = storageGTW.materializeLocal(sourceKey);
        Path workdir = null;

        try {
            workdir = Files.createTempDirectory("transcode-" + videoId);
            boolean hasAudio = hasAudioStream(sourcePath);

            List<String> cmd = new ArrayList<>();
            cmd.add("ffmpeg");
            cmd.add("-y");
            cmd.add("-i");
            cmd.add(sourcePath.toString());

            List<String> varStreamMap = new ArrayList<>();
            List<RenditionOutput> outputs = new ArrayList<>();

            for (int i = 0; i < ladder.size(); i++) {
                RenditionSpec spec = ladder.get(i);
                Path rendDir = workdir.resolve("cmaf").resolve(String.valueOf(i));
                Files.createDirectories(rendDir);

                cmd.addAll(List.of("-map", "0:v:0"));
                if (hasAudio) {
                    cmd.addAll(List.of("-map", "0:a:0"));
                }
                cmd.addAll(List.of(
                        "-c:v:" + i, "libx264",
                        "-preset", "fast",
                        "-profile:v:" + i, "main",
                        "-b:v:" + i, spec.bitrateKbps() + "k",
                        "-vf:v:" + i, "scale=-2:" + spec.height()
                ));
                if (hasAudio) {
                    cmd.addAll(List.of(
                            "-c:a:" + i, "aac",
                            "-b:a:" + i, "128k",
                            "-ac:" + i, "2"
                    ));
                }

                varStreamMap.add("v:" + i + (hasAudio ? ",a:" + i : "") + ",name:" + spec.label());

                String segKey = "videos/" + videoId + "/cmaf/" + i;
                outputs.add(new RenditionOutput(spec.label(), -1, spec.height(), spec.bitrateKbps(), segKey));
            }

            cmd.addAll(List.of(
                    "-f", "dash",
                    "-seg_duration", String.valueOf(segmentDuration),
                    "-use_template", "1",
                    "-use_timeline", "1",
                    "-init_seg_name", "cmaf/$RepresentationID$/init.mp4",
                    "-media_seg_name", "cmaf/$RepresentationID$/seg-$Number%05d$.m4s",
                    "-hls_playlist", "1",
                    "-hls_master_name", "master.m3u8",
                    "-hls_playlist_type", "vod",
                    "-var_stream_map", String.join(" ", varStreamMap),
                    workdir.resolve("manifest.mpd").toString()
            ));

            log.info("Iniciando transcodificação para vídeo {}", videoId);
            log.debug("Comando FFmpeg: {}", String.join(" ", cmd));

            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.directory(workdir.toFile());
            pb.redirectErrorStream(true);
            Process process = pb.start();

            String ffmpegOutput = new String(process.getInputStream().readAllBytes());
            int exit = process.waitFor();

            if (exit != 0) {
                log.error("FFmpeg falhou para vídeo {}: {}", videoId, ffmpegOutput);
                throw new BusinessException("Transcodificação falhou (código " + exit + ")");
            }

            String keyPrefix = "videos/" + videoId;
            storageGTW.putDirectory(keyPrefix, workdir);

            String dashKey = "videos/" + videoId + "/manifest.mpd";
            String hlsKey = "videos/" + videoId + "/master.m3u8";

            log.info("Transcodificação concluída para vídeo {} — {} renditions", videoId, outputs.size());
            return new TranscodeResult(outputs, dashKey, hlsKey);

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("Erro durante transcodificação: " + e.getMessage());
        } finally {
            try {
                Files.deleteIfExists(sourcePath);
            } catch (Exception ignored) {
            }
            if (workdir != null) {
                try {
                    Files.walk(workdir)
                            .sorted(Comparator.reverseOrder())
                            .forEach(p -> {
                                try {
                                    Files.deleteIfExists(p);
                                } catch (IOException ignored) {
                                }
                            });
                } catch (IOException ignored) {
                }
            }
        }
    }
}
