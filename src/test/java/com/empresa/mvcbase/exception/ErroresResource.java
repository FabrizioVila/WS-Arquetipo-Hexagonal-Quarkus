package com.empresa.mvcbase.exception;

import jakarta.persistence.OptimisticLockException;
import jakarta.validation.constraints.NotBlank;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;

/** Recurso solo de test: provoca errores sin depender del recurso de ejemplo. */
@Path("/errores-de-prueba")
public class ErroresResource {

    @GET
    @Path("/respuesta-invalida")
    @NotBlank
    public String respuestaInvalida() {
        return " ";
    }

    @GET
    @Path("/no-controlado")
    public String noControlado() {
        throw new IllegalStateException("detalle interno");
    }

    @GET
    @Path("/bloqueo-optimista")
    public String bloqueoOptimista() {
        throw new OptimisticLockException("detalle interno");
    }
}
