package com.empresa.mvcbase.adapter.in.rest.exception;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import tools.jackson.databind.exc.MismatchedInputException;

/**
 * JSON bien formado cuyo contenido no encaja con el contrato. El JSON mal formado y los enums inválidos llegan a
 * {@link WebApplicationExceptionMapper}, porque Quarkus los envuelve.
 */
@Provider
public class JsonExceptionMapper implements ExceptionMapper<MismatchedInputException> {

    @Override
    public Response toResponse(MismatchedInputException exception) {
        return ErrorResponseFactory.cuerpoInvalido(exception);
    }
}
