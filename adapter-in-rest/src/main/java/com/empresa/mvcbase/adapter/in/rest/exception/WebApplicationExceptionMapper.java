package com.empresa.mvcbase.adapter.in.rest.exception;

import com.empresa.mvcbase.domain.exception.CodigoError;

import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import lombok.extern.jbosslog.JBossLog;
import tools.jackson.core.JacksonException;

/** Errores que detecta el propio framework: ruta, método, formatos y conversión de parámetros. */
@JBossLog
@Provider
public class WebApplicationExceptionMapper implements ExceptionMapper<WebApplicationException> {

    @Override
    public Response toResponse(WebApplicationException exception) {
        if (exception.getCause() instanceof JacksonException jacksonException) {
            return ErrorResponseFactory.cuerpoInvalido(jacksonException);
        }
        return switch (exception.getResponse().getStatus()) {
            // JAX-RS responde 404 cuando no puede convertir un parámetro, y solo entonces hay una causa
            case 404 -> exception instanceof NotFoundException && exception.getCause() != null
                    ? ErrorResponseFactory.crear(CodigoErrorHttp.PETICION_INVALIDA)
                    : ErrorResponseFactory.crear(CodigoError.NO_ENCONTRADO);
            case 405 -> ErrorResponseFactory.crear(CodigoErrorHttp.METODO_NO_PERMITIDO);
            case 406 -> ErrorResponseFactory.crear(CodigoErrorHttp.FORMATO_NO_ACEPTABLE);
            case 415 -> ErrorResponseFactory.crear(CodigoErrorHttp.FORMATO_NO_SOPORTADO);
            default -> otroError(exception);
        };
    }

    private static Response otroError(WebApplicationException exception) {
        if (exception.getResponse().getStatus() < 500) {
            return ErrorResponseFactory.crear(CodigoErrorHttp.PETICION_INVALIDA);
        }
        log.error("Error no controlado", exception);
        return ErrorResponseFactory.crear(CodigoErrorHttp.ERROR_INTERNO);
    }
}
