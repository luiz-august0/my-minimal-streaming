package com.example.app.infra.service.media;

import com.example.app.core.exception.BusinessException;
import com.example.app.core.gateway.media.TranscoderGTW;
import com.example.app.infra.config.streaming.StreamingConfig;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.nio.file.*;
import java.util.*;

@Slf4j
@ApplicationScoped
@RequiredArgsConstructor
public class FfmpegTranscoderService implements TranscoderGTW {

    private final StreamingConfig streamingConfig;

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
        Path storageRoot = Path.of(streamingConfig.storageRoot());
        Path sourcePath = storageRoot.resolve(sourceKey).normalize();
        Path outputBase = storageRoot.resolve("videos").resolve(videoId.toString()).resolve("cmaf");

        try {
            Files.createDirectories(outputBase);

            boolean hasAudio = hasAudioStream(sourcePath);

            List<String> cmd = new ArrayList<>();
            cmd.add("ffmpeg");
            cmd.add("-y");
            cmd.add("-i"); cmd.add(sourcePath.toString());

            List<String> varStreamMap = new ArrayList<>();
            List<RenditionOutput> outputs = new ArrayList<>();

            for (int i = 0; i < ladder.size(); i++) {
                RenditionSpec spec = ladder.get(i);
                Path rendDir = outputBase.resolve(String.valueOf(i));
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

            String videoOutputBase = storageRoot.resolve("videos").resolve(videoId.toString()).toString();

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
                    videoOutputBase + "/manifest.mpd"
            ));

            log.info("Iniciando transcodificação para vídeo {}", videoId);
            log.debug("Comando FFmpeg: {}", String.join(" ", cmd));

            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.directory(storageRoot.resolve("videos").resolve(videoId.toString()).toFile());
            pb.redirectErrorStream(true);
            Process process = pb.start();

            String ffmpegOutput = new String(process.getInputStream().readAllBytes());
            int exit = process.waitFor();

            if (exit != 0) {
                log.error("FFmpeg falhou para vídeo {}: {}", videoId, ffmpegOutput);
                throw new BusinessException("Transcodificação falhou (código " + exit + ")");
            }

            String dashKey = "videos/" + videoId + "/manifest.mpd";
            String hlsKey = "videos/" + videoId + "/master.m3u8";

            List<RenditionOutput> finalOutputs = new ArrayList<>();
            for (RenditionOutput out : outputs) {
                Path initFile = storageRoot.resolve(out.segmentBaseKey()).resolve("init.mp4");
                int actualWidth = out.height();
                finalOutputs.add(new RenditionOutput(out.label(), actualWidth, out.height(), out.bitrateKbps(), out.segmentBaseKey()));
            }

            log.info("Transcodificação concluída para vídeo {} — {} renditions", videoId, finalOutputs.size());
            return new TranscodeResult(finalOutputs, dashKey, hlsKey);

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("Erro durante transcodificação: " + e.getMessage());
        }
    }
}
