package com.empresa.mvcbase.adapter.in.rest.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Códigos públicos y estables de los errores propios de HTTP. Los tres primeros dígitos son el estado de la respuesta.
 * Los errores de negocio van en {@code CodigoError}, y un código no puede repetirse entre ambos catálogos.
 */
@Getter
@RequiredArgsConstructor
enum CodigoErrorHttp {

    CUERPO_INVALIDO(400002, "Cuerpo inválido", "El cuerpo de la petición no se puede leer"),
    PETICION_INVALIDA(400003, "Petición inválida", "La petición no es válida"),
    METODO_NO_PERMITIDO(405001, "Método no permitido", "El método no está permitido para este recurso"),
    FORMATO_NO_ACEPTABLE(406001, "Formato no aceptable", "El formato solicitado no está disponible"),
    FORMATO_NO_SOPORTADO(415001, "Formato no soportado", "El formato del cuerpo no está soportado"),
    ERROR_INTERNO(500001, "Error interno", "Ocurrió un error interno");

    private final int codigo;
    private final String titulo;
    private final String mensaje;
}
