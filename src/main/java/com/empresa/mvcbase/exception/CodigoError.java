package com.empresa.mvcbase.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Códigos públicos estables de error. Los tres primeros dígitos son el estado HTTP. */
@Getter
@RequiredArgsConstructor
public enum CodigoError {

    VALIDACION(400001, "Datos inválidos", "La petición tiene datos inválidos"),
    CUERPO_INVALIDO(400002, "Cuerpo inválido", "El cuerpo de la petición no se puede leer"),
    PETICION_INVALIDA(400003, "Petición inválida", "La petición no es válida"),
    NO_ENCONTRADO(404001, "Recurso no encontrado", "No existe el recurso solicitado"),
    METODO_NO_PERMITIDO(405001, "Método no permitido", "El método no está permitido para este recurso"),
    FORMATO_NO_ACEPTABLE(406001, "Formato no aceptable", "El formato solicitado no está disponible"),
    DUPLICADO(409001, "Documento duplicado", "Ya existe un registro con los mismos datos únicos"),
    CONFLICTO_VERSION(409002, "Conflicto de versión", "El registro fue modificado por otra petición. Vuelva a leerlo"),
    FORMATO_NO_SOPORTADO(415001, "Formato no soportado", "El formato del cuerpo no está soportado"),
    ERROR_INTERNO(500001, "Error interno", "Ocurrió un error interno");

    private final int codigo;
    private final String titulo;
    private final String mensaje;

    public int getHttp() {
        return codigo / 1000;
    }
}
