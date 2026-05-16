package com.example.app.infra.exception.handlers;

import com.example.app.core.domain.usecase.video.GetMediaResourceUC;
import com.example.app.core.exception.BusinessException;
import com.example.app.core.exception.ValidatorException;
import com.example.app.core.util.DateUtil;
import com.example.app.infra.exception.classes.ErrorResponse;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

public class ExceptionHandler {

    @Provider
    public static class AppExceptionMapper implements ExceptionMapper<BusinessException> {

        @Context
        UriInfo uriInfo;

        @Override
        public Response toResponse(BusinessException e) {
            if (e instanceof GetMediaResourceUC.VideoNotReadyException) {
                ErrorResponse err = new ErrorResponse(DateUtil.getDate(), 409, e.getClass().getName(), e.getMessage(), uriInfo.getPath());
                return Response.status(409).entity(err).build();
            }
            String msg = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
            if (msg.contains("não encontrado") || msg.contains("not found")) {
                ErrorResponse err = new ErrorResponse(DateUtil.getDate(), 404, e.getClass().getName(), e.getMessage(), uriInfo.getPath());
                return Response.status(Response.Status.NOT_FOUND).entity(err).build();
            }
            ErrorResponse err = new ErrorResponse(DateUtil.getDate(), Response.Status.BAD_REQUEST.getStatusCode(), e.getClass().getName(), e.getMessage(), uriInfo.getPath());
            return Response.status(Response.Status.BAD_REQUEST).entity(err).build();
        }
    }

    @Provider
    public static class ValidatorExceptionMapper implements ExceptionMapper<ValidatorException> {

        @Context
        UriInfo uriInfo;

        @Override
        public Response toResponse(ValidatorException e) {
            ErrorResponse err = new ErrorResponse(DateUtil.getDate(), Response.Status.BAD_REQUEST.getStatusCode(), e.getClass().getName(), e.getMessage(), uriInfo.getPath());
            return Response.status(Response.Status.BAD_REQUEST).entity(err).build();
        }
    }

    @Provider
    public static class RuntimeExceptionMapper implements ExceptionMapper<RuntimeException> {

        @Context
        UriInfo uriInfo;

        @Override
        public Response toResponse(RuntimeException e) {
            ErrorResponse err = new ErrorResponse(DateUtil.getDate(), Response.Status.INTERNAL_SERVER_ERROR.getStatusCode(), e.getClass().getName(), e.getMessage(), uriInfo.getPath());
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR).entity(err).build();
        }
    }

}
