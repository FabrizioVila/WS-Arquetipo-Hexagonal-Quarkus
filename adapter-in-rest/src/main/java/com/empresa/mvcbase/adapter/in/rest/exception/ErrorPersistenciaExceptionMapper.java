package com.empresa.mvcbase.adapter.in.rest.exception;

import com.empresa.mvcbase.application.exception.ErrorPersistenciaException;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import lombok.extern.jbosslog.JBossLog;

/** Fallos técnicos de la persistencia: la causa queda en el log y el cliente recibe un mensaje genérico. */
@JBossLog
@Provider
public class ErrorPersistenciaExceptionMapper implements ExceptionMapper<ErrorPersistenciaException> {

    @Override
    public Response toResponse(ErrorPersistenciaException exception) {
        log.error("Error no controlado de persistencia", exception.getCause());
        return ErrorResponseFactory.crear(CodigoErrorHttp.ERROR_INTERNO);
    }
}
