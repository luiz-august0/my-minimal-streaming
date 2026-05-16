import type { VideoStatus } from "@/types/domains/video";

const styles: Record<VideoStatus, string> = {
  PENDING: "bg-yellow-100 text-yellow-800",
  PROCESSING: "bg-blue-100 text-blue-800",
  READY: "bg-green-100 text-green-800",
  FAILED: "bg-red-100 text-red-800",
};

const labels: Record<VideoStatus, string> = {
  PENDING: "Aguardando",
  PROCESSING: "Processando",
  READY: "Pronto",
  FAILED: "Falhou",
};

interface VideoStatusBadgeProps {
  status: VideoStatus;
}

export function VideoStatusBadge({ status }: VideoStatusBadgeProps) {
  return (
    <span className={`px-2 py-1 rounded-full text-xs font-medium ${styles[status]}`}>
      {labels[status]}
    </span>
  );
}
