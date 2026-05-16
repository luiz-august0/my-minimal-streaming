import { z } from "zod";

export const VideoStatusSchema = z.enum([
  "PENDING",
  "PROCESSING",
  "READY",
  "FAILED",
]);
export type VideoStatus = z.infer<typeof VideoStatusSchema>;

export const RenditionSchema = z.object({
  label: z.string(),
  width: z.number().int(),
  height: z.number().int(),
  videoBitrateKbps: z.number().int(),
});
export type Rendition = z.infer<typeof RenditionSchema>;

export const VideoListItemSchema = z.object({
  id: z.string().uuid(),
  title: z.string(),
  status: VideoStatusSchema,
  createdAt: z.string(),
});
export type VideoListItem = z.infer<typeof VideoListItemSchema>;

export const VideoSchema = z.object({
  id: z.string().uuid(),
  title: z.string(),
  status: VideoStatusSchema,
  errorMessage: z.string().nullable().optional(),
  durationSeconds: z.number().int().nullable().optional(),
  renditions: z.array(RenditionSchema),
  dashUrl: z.string().nullable().optional(),
  hlsUrl: z.string().nullable().optional(),
});
export type Video = z.infer<typeof VideoSchema>;

export const UploadResultSchema = z.object({
  id: z.string().uuid(),
  status: VideoStatusSchema,
});
export type UploadResult = z.infer<typeof UploadResultSchema>;
