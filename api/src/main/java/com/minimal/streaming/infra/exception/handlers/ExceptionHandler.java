package com.minimal.streaming.infra.exception.handlers;

import com.minimal.streaming.core.exception.BusinessException;
import com.minimal.streaming.core.exception.ValidatorException;
import com.minimal.streaming.core.util.DateUtil;
import com.minimal.streaming.infra.exception.classes.ErrorResponse;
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
