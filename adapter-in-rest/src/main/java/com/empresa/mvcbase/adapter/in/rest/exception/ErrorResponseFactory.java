package com.empresa.mvcbase.adapter.in.rest.exception;

import java.net.URI;
import java.util.List;
import java.util.stream.Collectors;

import com.empresa.mvcbase.adapter.in.rest.dto.ErrorDetalleDto;
import com.empresa.mvcbase.adapter.in.rest.dto.ProblemDetailDto;
import com.empresa.mvcbase.domain.exception.CodigoError;
import com.empresa.mvcbase.domain.exception.DetalleError;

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
        return crear(codigoError.getCodigo(), codigoError.getTitulo(), mensaje, detalles);
    }

    static Response crear(CodigoErrorHttp codigoError) {
        return crear(codigoError, List.of());
    }

    private static Response crear(CodigoErrorHttp codigoError, List<DetalleError> detalles) {
        return crear(codigoError.getCodigo(), codigoError.getTitulo(), codigoError.getMensaje(), detalles);
    }

    private static Response crear(int codigo, String titulo, String mensaje, List<DetalleError> detalles) {
        // En ambos catálogos los tres primeros dígitos son el estado HTTP
        int estadoHttp = codigo / 1000;
        ProblemDetailDto cuerpo = new ProblemDetailDto()
                .type(URI.create("urn:empresa:problem:" + codigo))
                .title(titulo)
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
        return crear(CodigoErrorHttp.CUERPO_INVALIDO, detalles);
    }
}
