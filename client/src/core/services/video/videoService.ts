import { publicApiClient } from "@/core/http/httpClient";
import type { UploadResult, Video, VideoListItem } from "@/types/domains/video";
import {
  UploadResultSchema,
  VideoListItemSchema,
  VideoSchema,
} from "@/types/domains/video";
import { z } from "zod";

export async function uploadVideo(file: File): Promise<UploadResult> {
  const form = new FormData();
  form.append("file", file, file.name);
  const { data } = await publicApiClient.post<UploadResult>("/videos", form);
  return UploadResultSchema.parse(data);
}

export async function listVideos(): Promise<VideoListItem[]> {
  const { data } = await publicApiClient.get<VideoListItem[]>("/videos");
  return z.array(VideoListItemSchema).parse(data);
}

export async function getVideo(id: string): Promise<Video> {
  const { data } = await publicApiClient.get<Video>(`/videos/${id}`);
  return VideoSchema.parse(data);
}
