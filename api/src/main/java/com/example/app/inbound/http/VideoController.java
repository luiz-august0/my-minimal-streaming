package com.example.app.inbound.http;

import com.example.app.core.domain.usecase.video.GetVideoUC;
import com.example.app.core.domain.usecase.video.ListVideosUC;
import com.example.app.core.domain.usecase.video.UploadVideoUC;
import com.example.app.core.dto.record.UploadResultRecord;
import com.example.app.core.dto.record.VideoListItemRecord;
import com.example.app.core.dto.record.VideoRecord;
import com.example.app.core.exception.ValidatorException;
import com.example.app.infra.constants.PrefixPathConstant;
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
