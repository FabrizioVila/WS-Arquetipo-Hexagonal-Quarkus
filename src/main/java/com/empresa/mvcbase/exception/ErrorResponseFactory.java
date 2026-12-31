package com.empresa.mvcbase.exception;

import java.net.URI;
import java.util.List;
import java.util.stream.Collectors;

import com.empresa.mvcbase.dto.ErrorDetalleDto;
import com.empresa.mvcbase.dto.ProblemDetailDto;

import jakarta.ws.rs.core.Response;
import tools.jackson.core.JacksonException;

/** Único lugar donde se construye el cuerpo de error del contrato. */
final class ErrorResponseFactory {

    private static final String PROBLEM_JSON = "application/problem+json";

    private ErrorResponseFactory() {
    }

    static Response crear(CodigoError codigoError) {
        return crear(codigoError, codigoError.getMensaje(), List.of());
    }

    static Response crear(CodigoError codigoError, String mensaje, List<DetalleError> detalles) {
        int codigo = codigoError.getCodigo();
        int estadoHttp = codigoError.getHttp();
        ProblemDetailDto cuerpo = new ProblemDetailDto()
                .type(URI.create("urn:empresa:problem:" + codigo))
                .title(codigoError.getTitulo())
                .status(estadoHttp)
                .detail(mensaje)
                .code(codigo)
                .errors(detalles.isEmpty()
                        ? null
                        : detalles.stream()
                                .map(detalle -> new ErrorDetalleDto().campo(detalle.campo()).mensaje(detalle.mensaje()))
                                .toList());
        return Response.status(estadoHttp).type(PROBLEM_JSON).entity(cuerpo).build();
    }

    /** El mensaje de Jackson no se devuelve: incluye nombres de clases y el valor recibido. */
    static Response cuerpoInvalido(JacksonException exception) {
        String campo = exception.getPath().stream()
                .map(JacksonException.Reference::getPropertyName)
                .filter(nombre -> nombre != null)
                .collect(Collectors.joining("."));
        List<DetalleError> detalles = campo.isEmpty()
                ? List.of()
                : List.of(new DetalleError(campo, "tiene un valor o formato no admitido"));
        return crear(CodigoError.CUERPO_INVALIDO, CodigoError.CUERPO_INVALIDO.getMensaje(), detalles);
    }
}
