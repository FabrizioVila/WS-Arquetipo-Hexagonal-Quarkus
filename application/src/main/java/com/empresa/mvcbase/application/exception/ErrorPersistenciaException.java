package com.empresa.mvcbase.application.exception;

/** Fallo técnico de la persistencia, sin relación con una regla de negocio. La causa conserva el error original. */
public class ErrorPersistenciaException extends RuntimeException {

    public ErrorPersistenciaException(Throwable causa) {
        super("Error de persistencia", causa);
    }
}
