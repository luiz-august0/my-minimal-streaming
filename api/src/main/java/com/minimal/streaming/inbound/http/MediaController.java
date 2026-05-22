package com.minimal.streaming.inbound.http;

import com.minimal.streaming.core.domain.usecase.video.GetMediaResourceUC;
import com.minimal.streaming.core.dto.record.MediaResourceRecord;
import com.minimal.streaming.infra.constants.PrefixPathConstant;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@ApplicationScoped
@RequiredArgsConstructor
@Path(PrefixPathConstant.PREFIX_PATH + "/videos/{id}")
public class MediaController {

    private static final String DASH_XML = "application/dash+xml";
    private static final String HLS_M3U8 = "application/vnd.apple.mpegurl";
    private static final String MP4_SEGMENT = "video/iso.segment";
    private static final String MP4_INIT = "video/mp4";

    private final GetMediaResourceUC getMediaResourceUC;

    @GET
    @Path("/manifest.mpd")
    @Produces(DASH_XML)
    public Response getManifest(@PathParam("id") UUID id) {
        String key = "videos/" + id + "/manifest.mpd";
        MediaResourceRecord resource = getMediaResourceUC.execute(id, key, DASH_XML);
        return Response.ok(resource.stream(), DASH_XML)
                .header(HttpHeaders.CONTENT_LENGTH, resource.contentLength())
                .build();
    }

    @GET
    @Path("/master.m3u8")
    @Produces(HLS_M3U8)
    public Response getMasterPlaylist(@PathParam("id") UUID id) {
        String key = "videos/" + id + "/master.m3u8";
        MediaResourceRecord resource = getMediaResourceUC.execute(id, key, HLS_M3U8);
        return Response.ok(resource.stream(), HLS_M3U8)
                .header(HttpHeaders.CONTENT_LENGTH, resource.contentLength())
                .build();
    }

    @GET
    @Path("/{path:.+}")
    public Response getMediaSegment(
            @PathParam("id") UUID id,
            @PathParam("path") String path,
            @HeaderParam("Range") String rangeHeader
    ) {
        String key = "videos/" + id + "/" + path;
        String contentType = resolveContentType(path);

        if (rangeHeader != null && rangeHeader.startsWith("bytes=")) {
            long totalSize = getMediaResourceUC.execute(id, key, contentType).contentLength();
            long[] range = parseRange(rangeHeader, totalSize);
            long start = range[0];
            long end = range[1];
            MediaResourceRecord resource = getMediaResourceUC.executeRange(id, key, contentType, start, end);
            return Response.status(206)
                    .entity(resource.stream())
                    .type(contentType)
                    .header(HttpHeaders.CONTENT_LENGTH, resource.contentLength())
                    .header("Content-Range", "bytes " + start + "-" + end + "/" + totalSize)
                    .header("Accept-Ranges", "bytes")
                    .build();
        }

        MediaResourceRecord resource = getMediaResourceUC.execute(id, key, contentType);
        return Response.ok(resource.stream(), contentType)
                .header(HttpHeaders.CONTENT_LENGTH, resource.contentLength())
                .header("Accept-Ranges", "bytes")
                .build();
    }

    private String resolveContentType(String path) {
        if (path.endsWith(".m4s")) return MP4_SEGMENT;
        if (path.endsWith("init.mp4")) return MP4_INIT;
        if (path.endsWith(".m3u8")) return HLS_M3U8;
        if (path.endsWith(".mpd")) return DASH_XML;
        return "application/octet-stream";
    }

    private long[] parseRange(String rangeHeader, long totalSize) {
        String range = rangeHeader.substring("bytes=".length());
        String[] parts = range.split("-");
        long start = Long.parseLong(parts[0].trim());
        long end = (parts.length > 1 && !parts[1].isBlank())
                ? Long.parseLong(parts[1].trim())
                : totalSize - 1;
        return new long[]{start, end};
    }
}
