package com.empresa.mvcbase.exception;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class NegocioExceptionMapper implements ExceptionMapper<NegocioException> {

    @Override
    public Response toResponse(NegocioException exception) {
        return ErrorResponseFactory.crear(
                exception.getCodigoError(), exception.getMessage(), exception.getDetalles());
    }
}
