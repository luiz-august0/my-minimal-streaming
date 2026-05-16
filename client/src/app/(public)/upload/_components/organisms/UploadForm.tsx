"use client";

import { useRouter } from "next/navigation";
import { useRef, useState } from "react";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { uploadVideo } from "@/core/services/video/videoService";

export function UploadForm() {
  const router = useRouter();
  const queryClient = useQueryClient();
  const inputRef = useRef<HTMLInputElement>(null);
  const [selectedFile, setSelectedFile] = useState<File | null>(null);

  const mutation = useMutation({
    mutationFn: (file: File) => uploadVideo(file),
    onSuccess: (result) => {
      toast.success("Vídeo enviado! Processando...");
      queryClient.invalidateQueries({ queryKey: ["videos"] });
      router.push(`/videos/${result.id}`);
    },
    onError: () => {
      toast.error("Erro ao enviar o vídeo. Verifique o arquivo e tente novamente.");
    },
  });

  function handleFileChange(e: React.ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0] ?? null;
    setSelectedFile(file);
  }

  function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!selectedFile) {
      toast.warning("Selecione um vídeo para enviar.");
      return;
    }
    mutation.mutate(selectedFile);
  }

  return (
    <form onSubmit={handleSubmit} className="flex flex-col gap-4 max-w-md">
      <div className="border-2 border-dashed rounded-lg p-8 text-center cursor-pointer hover:border-primary transition-colors"
           onClick={() => inputRef.current?.click()}>
        <input
          ref={inputRef}
          type="file"
          accept="video/*"
          className="hidden"
          onChange={handleFileChange}
        />
        {selectedFile ? (
          <p className="text-sm font-medium">{selectedFile.name}</p>
        ) : (
          <p className="text-sm text-muted-foreground">
            Clique para selecionar um vídeo (máx. 500MB)
          </p>
        )}
      </div>

      <Button type="submit" disabled={!selectedFile || mutation.isPending}>
        {mutation.isPending ? "Enviando..." : "Enviar vídeo"}
      </Button>
    </form>
  );
}
