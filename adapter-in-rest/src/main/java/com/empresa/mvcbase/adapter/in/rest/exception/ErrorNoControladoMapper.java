package com.empresa.mvcbase.adapter.in.rest.exception;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import lombok.extern.jbosslog.JBossLog;

/** Último recurso: el detalle queda en el log y el cliente recibe un mensaje genérico. */
@JBossLog
@Provider
public class ErrorNoControladoMapper implements ExceptionMapper<Throwable> {

    @Override
    public Response toResponse(Throwable exception) {
        log.error("Error no controlado", exception);
        return ErrorResponseFactory.crear(CodigoErrorHttp.ERROR_INTERNO);
    }
}
