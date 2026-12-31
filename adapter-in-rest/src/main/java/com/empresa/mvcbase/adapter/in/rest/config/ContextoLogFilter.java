package com.empresa.mvcbase.adapter.in.rest.config;

import java.util.List;

import org.jboss.logging.MDC;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.ext.Provider;

/** Añade a cada log los headers de contexto. {@code ipUsuario} queda fuera a propósito: es un dato personal. */
@Provider
public class ContextoLogFilter implements ContainerRequestFilter, ContainerResponseFilter {

    private static final List<String> HEADERS = List.of("idTransaccion", "aplicacion", "negocio");

    @Override
    public void filter(ContainerRequestContext request) {
        HEADERS.forEach(header -> {
            String valor = request.getHeaderString(header);
            if (valor != null) {
                MDC.put(header, valor);
            }
        });
    }

    @Override
    public void filter(ContainerRequestContext request, ContainerResponseContext response) {
        HEADERS.forEach(MDC::remove);
    }
}
