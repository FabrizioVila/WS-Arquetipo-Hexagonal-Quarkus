package com.empresa.mvcbase.exception;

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
        CodigoError codigoError = codigoError(exception);
        if (codigoError == CodigoError.ERROR_INTERNO) {
            log.error("Error no controlado", exception);
        }
        return ErrorResponseFactory.crear(codigoError);
    }

    private static CodigoError codigoError(WebApplicationException exception) {
        int http = exception.getResponse().getStatus();
        return switch (http) {
            // JAX-RS responde 404 cuando no puede convertir un parámetro, y solo entonces hay una causa
            case 404 -> exception instanceof NotFoundException && exception.getCause() != null
                    ? CodigoError.PETICION_INVALIDA
                    : CodigoError.NO_ENCONTRADO;
            case 405 -> CodigoError.METODO_NO_PERMITIDO;
            case 406 -> CodigoError.FORMATO_NO_ACEPTABLE;
            case 415 -> CodigoError.FORMATO_NO_SOPORTADO;
            default -> http < 500 ? CodigoError.PETICION_INVALIDA : CodigoError.ERROR_INTERNO;
        };
    }
}
