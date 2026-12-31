package com.empresa.mvcbase.adapter.in.rest.exception;

import java.util.Comparator;
import java.util.List;
import java.util.stream.StreamSupport;

import com.empresa.mvcbase.domain.exception.CodigoError;
import com.empresa.mvcbase.domain.exception.DetalleError;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.ElementKind;
import lombok.extern.jbosslog.JBossLog;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/** Datos que no cumplen las validaciones del contrato. */
@JBossLog
@Provider
public class ValidacionExceptionMapper implements ExceptionMapper<ConstraintViolationException> {

    @Override
    public Response toResponse(ConstraintViolationException exception) {
        boolean respuestaInvalida = exception.getConstraintViolations().stream()
                .flatMap(violacion -> StreamSupport.stream(violacion.getPropertyPath().spliterator(), false))
                .anyMatch(nodo -> nodo.getKind() == ElementKind.RETURN_VALUE);
        if (respuestaInvalida) {
            log.error("La respuesta incumple el contrato de validación");
            return ErrorResponseFactory.crear(CodigoErrorHttp.ERROR_INTERNO);
        }
        List<DetalleError> detalles = exception.getConstraintViolations().stream()
                .map(violacion -> new DetalleError(campo(violacion), violacion.getMessage()))
                .distinct()
                .sorted(Comparator.comparing(DetalleError::campo).thenComparing(DetalleError::mensaje))
                .toList();
        return ErrorResponseFactory.crear(CodigoError.VALIDACION, CodigoError.VALIDACION.getMensaje(), detalles);
    }

    /** La ruta es {@code metodo.parametro} o {@code metodo.cuerpo.campo}: solo interesa la última parte. */
    private static String campo(ConstraintViolation<?> violacion) {
        String[] partes = violacion.getPropertyPath().toString().split("\\.", 3);
        String campo = partes[partes.length - 1];
        // El cuerpo ausente se informaría con el nombre de la clase generada
        return campo.endsWith("Dto") ? "body" : campo;
    }
}
