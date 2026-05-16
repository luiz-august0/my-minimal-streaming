"use client";

import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { listVideos } from "@/core/services/video/videoService";
import type { VideoListItem } from "@/types/domains/video";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { VideoStatusBadge } from "./_components/molecules/VideoStatusBadge";

function isTransient(status: VideoListItem["status"]) {
  return status === "PENDING" || status === "PROCESSING";
}

export default function HomePage() {
  const { data: videos, isLoading } = useQuery({
    queryKey: ["videos"],
    queryFn: listVideos,
    refetchInterval: (query) => {
      const data = query.state.data;
      if (data?.some((v) => isTransient(v.status))) return 3000;
      return false;
    },
  });

  return (
    <main className="container mx-auto px-4 py-8">
      <div className="flex items-center justify-between mb-6">
        <h1 className="text-2xl font-bold">Vídeos</h1>
        <Button asChild>
          <Link href="/upload">Enviar vídeo</Link>
        </Button>
      </div>

      {isLoading && (
        <div className="flex flex-col gap-3">
          {[1, 2, 3].map((i) => (
            <Skeleton key={i} className="h-16 w-full rounded-lg" />
          ))}
        </div>
      )}

      {!isLoading && (!videos || videos.length === 0) && (
        <p className="text-muted-foreground">
          Nenhum vídeo encontrado. Envie o primeiro!
        </p>
      )}

      {videos && videos.length > 0 && (
        <ul className="flex flex-col gap-3">
          {videos.map((video) => (
            <li key={video.id}
                className="border rounded-lg p-4 flex items-center justify-between hover:bg-muted/50 transition-colors">
              <div>
                <p className="font-medium">{video.title}</p>
                <p className="text-sm text-muted-foreground">
                  {new Date(video.createdAt).toLocaleString("pt-BR")}
                </p>
              </div>
              <div className="flex items-center gap-3">
                <VideoStatusBadge status={video.status} />
                {video.status === "READY" && (
                  <Button variant="outline" size="sm" asChild>
                    <Link href={`/videos/${video.id}`}>Assistir</Link>
                  </Button>
                )}
              </div>
            </li>
          ))}
        </ul>
      )}
    </main>
  );
}

