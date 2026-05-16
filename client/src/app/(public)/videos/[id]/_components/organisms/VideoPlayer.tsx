"use client";

import { useEffect, useRef, useState } from "react";
import { ToggleGroup, ToggleGroupItem } from "@/components/ui/toggle-group";

type Protocol = "DASH" | "HLS";

interface VideoPlayerProps {
  dashUrl: string;
  hlsUrl: string;
}

export function VideoPlayer({ dashUrl, hlsUrl }: VideoPlayerProps) {
  const videoRef = useRef<HTMLVideoElement>(null);
  const [protocol, setProtocol] = useState<Protocol>("DASH");
  const playerRef = useRef<unknown>(null);

  useEffect(() => {
    const video = videoRef.current;
    if (!video) return;

    const savedTime = video.currentTime;

    function cleanup() {
      if (!video) return;
      if (playerRef.current) {
        try {
          (playerRef.current as { destroy: () => void }).destroy();
        } catch {}
        playerRef.current = null;
      }
      video.src = "";
      video.load();
    }

    cleanup();

    if (protocol === "DASH") {
      import("dashjs").then((dashjs) => {
        const player = dashjs.default.MediaPlayer().create();
        player.initialize(video, dashUrl, true);
        playerRef.current = player;
        if (savedTime > 0) {
          video.addEventListener("loadedmetadata", () => {
            video.currentTime = savedTime;
          }, { once: true });
        }
      });
    } else {
      if (video.canPlayType("application/vnd.apple.mpegurl")) {
        video.src = hlsUrl;
        video.load();
        video.play().catch(() => {});
        if (savedTime > 0) {
          video.addEventListener("loadedmetadata", () => {
            video.currentTime = savedTime;
          }, { once: true });
        }
      } else {
        import("hls.js").then((HlsModule) => {
          const Hls = HlsModule.default;
          if (Hls.isSupported()) {
            const hls = new Hls();
            hls.loadSource(hlsUrl);
            hls.attachMedia(video);
            hls.on(Hls.Events.MANIFEST_PARSED, () => {
              video.play().catch(() => {});
              if (savedTime > 0) video.currentTime = savedTime;
            });
            playerRef.current = hls;
          }
        });
      }
    }

    return cleanup;
  }, [protocol, dashUrl, hlsUrl]);

  function handleProtocolChange(value: string) {
    if (value === "DASH" || value === "HLS") {
      setProtocol(value);
    }
  }

  return (
    <div className="flex flex-col gap-4">
      <video
        ref={videoRef}
        controls
        autoPlay
        className="w-full rounded-lg bg-black aspect-video"
      />
      <div className="flex items-center gap-2">
        <span className="text-sm text-muted-foreground">Protocolo:</span>
        <ToggleGroup type="single" value={protocol} onValueChange={handleProtocolChange}>
          <ToggleGroupItem value="DASH" aria-label="DASH">DASH</ToggleGroupItem>
          <ToggleGroupItem value="HLS" aria-label="HLS">HLS</ToggleGroupItem>
        </ToggleGroup>
      </div>
    </div>
  );
}
