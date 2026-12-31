package com.empresa.mvcbase.domain.exception;

import java.util.List;

import lombok.Getter;

/** Incumplimiento de una regla de negocio. El código identifica el error ante el consumidor. */
@Getter
public class NegocioException extends RuntimeException {

    private final CodigoError codigoError;
    private final transient List<DetalleError> detalles;

    public NegocioException(CodigoError codigoError) {
        this(codigoError, codigoError.getMensaje());
    }

    public NegocioException(CodigoError codigoError, String mensaje, DetalleError... detalles) {
        super(mensaje);
        this.codigoError = codigoError;
        this.detalles = List.of(detalles);
    }
}
