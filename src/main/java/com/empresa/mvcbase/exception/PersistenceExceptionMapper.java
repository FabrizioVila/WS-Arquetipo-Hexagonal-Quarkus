package com.empresa.mvcbase.exception;

import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.ConstraintViolationException.ConstraintKind;
import org.hibernate.exception.SnapshotIsolationException;

import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.PersistenceException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import lombok.extern.jbosslog.JBossLog;

/** Conflictos entre peticiones simultáneas, que solo detecta la base de datos. */
@JBossLog
@Provider
public class PersistenceExceptionMapper implements ExceptionMapper<PersistenceException> {

    @Override
    public Response toResponse(PersistenceException exception) {
        // Según la operación, Hibernate lanza la excepción directamente o envuelta
        for (Throwable causa = exception; causa != null; causa = causa.getCause()) {
            if (causa instanceof ConstraintViolationException violacion
                    && violacion.getKind() == ConstraintKind.UNIQUE) {
                return ErrorResponseFactory.crear(CodigoError.DUPLICADO);
            }
            // SnapshotIsolation: MariaDB 11.6+ rechaza la escritura antes de que Hibernate compare la versión
            if (causa instanceof OptimisticLockException || causa instanceof SnapshotIsolationException) {
                return ErrorResponseFactory.crear(CodigoError.CONFLICTO_VERSION);
            }
        }
        log.error("Error no controlado de persistencia", exception);
        return ErrorResponseFactory.crear(CodigoError.ERROR_INTERNO);
    }
}
