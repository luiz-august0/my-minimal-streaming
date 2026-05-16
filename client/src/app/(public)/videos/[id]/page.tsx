"use client";

import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { getVideo } from "@/core/services/video/videoService";
import { VideoPlayer } from "./_components/organisms/VideoPlayer";
import { Skeleton } from "@/components/ui/skeleton";
import { Button } from "@/components/ui/button";

interface PageProps {
  params: { id: string };
}

export default function VideoPage({ params }: PageProps) {
  const { id } = params;

  const { data: video, isLoading } = useQuery({
    queryKey: ["video", id],
    queryFn: () => getVideo(id),
    refetchInterval: (query) => {
      const s = query.state.data?.status;
      return s === "PENDING" || s === "PROCESSING" ? 3000 : false;
    },
  });

  return (
    <main className="container mx-auto px-4 py-8 max-w-4xl">
      <div className="mb-4">
        <Button variant="ghost" size="sm" asChild>
          <Link href="/">← Voltar</Link>
        </Button>
      </div>

      {isLoading && <Skeleton className="w-full aspect-video rounded-lg" />}

      {video && (
        <>
          <h1 className="text-xl font-bold mb-4">{video.title}</h1>

          {video.status === "READY" && video.dashUrl && video.hlsUrl && (
            <VideoPlayer dashUrl={video.dashUrl} hlsUrl={video.hlsUrl} />
          )}

          {(video.status === "PENDING" || video.status === "PROCESSING") && (
            <div className="w-full aspect-video rounded-lg bg-muted flex items-center justify-center">
              <div className="text-center">
                <p className="text-muted-foreground">Processando vídeo...</p>
                <p className="text-sm text-muted-foreground mt-1">
                  Status: {video.status === "PENDING" ? "Aguardando" : "Processando"}
                </p>
              </div>
            </div>
          )}

          {video.status === "FAILED" && (
            <div className="w-full aspect-video rounded-lg bg-destructive/10 border border-destructive flex items-center justify-center p-8">
              <div className="text-center">
                <p className="font-medium text-destructive">Falha no processamento</p>
                {video.errorMessage && (
                  <p className="text-sm text-muted-foreground mt-2">{video.errorMessage}</p>
                )}
              </div>
            </div>
          )}

          {video.renditions && video.renditions.length > 0 && (
            <div className="mt-6">
              <h2 className="text-sm font-medium mb-2 text-muted-foreground">Qualidades disponíveis</h2>
              <div className="flex gap-2">
                {video.renditions.map((r) => (
                  <span key={r.label} className="px-2 py-1 bg-muted rounded text-xs">
                    {r.label} — {r.videoBitrateKbps} kbps
                  </span>
                ))}
              </div>
            </div>
          )}
        </>
      )}
    </main>
  );
}
