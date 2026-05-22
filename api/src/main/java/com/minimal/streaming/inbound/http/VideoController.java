package com.minimal.streaming.inbound.http;

import com.minimal.streaming.core.domain.usecase.video.GetVideoUC;
import com.minimal.streaming.core.domain.usecase.video.ListVideosUC;
import com.minimal.streaming.core.domain.usecase.video.UploadVideoUC;
import com.minimal.streaming.core.dto.record.UploadResultRecord;
import com.minimal.streaming.core.dto.record.VideoListItemRecord;
import com.minimal.streaming.core.dto.record.VideoRecord;
import com.minimal.streaming.core.exception.ValidatorException;
import com.minimal.streaming.infra.constants.PrefixPathConstant;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import org.jboss.resteasy.reactive.multipart.FileUpload;
import org.jboss.resteasy.reactive.RestForm;

import java.io.FileInputStream;
import java.util.List;
import java.util.UUID;

@ApplicationScoped
@RequiredArgsConstructor
@Path(PrefixPathConstant.PREFIX_PATH + "/videos")
@Produces(MediaType.APPLICATION_JSON)
public class VideoController {

    private final UploadVideoUC uploadVideoUC;
    private final ListVideosUC listVideosUC;
    private final GetVideoUC getVideoUC;

    @POST
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    public Response upload(@RestForm("file") FileUpload file) throws Exception {
        if (file == null) {
            throw new ValidatorException("Arquivo é obrigatório");
        }
        String contentType = file.contentType() != null ? file.contentType() : "application/octet-stream";
        String filename = file.fileName() != null ? file.fileName() : "upload";
        long size = file.size();

        try (var stream = new FileInputStream(file.uploadedFile().toFile())) {
            UploadResultRecord result = uploadVideoUC.execute(filename, stream, size, contentType);
            return Response.status(Response.Status.CREATED).entity(result).build();
        }
    }

    @GET
    public List<VideoListItemRecord> list() {
        return listVideosUC.execute();
    }

    @GET
    @Path("/{id}")
    public VideoRecord get(@PathParam("id") UUID id) {
        return getVideoUC.execute(id);
    }
}
