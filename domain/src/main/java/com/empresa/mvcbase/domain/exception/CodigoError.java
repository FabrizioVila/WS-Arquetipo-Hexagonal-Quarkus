package com.empresa.mvcbase.domain.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Códigos públicos y estables de los errores de negocio. Los tres primeros dígitos los clasifican, y cada adaptador de
 * entrada decide cómo responder. Los errores propios de un protocolo van en el catálogo de su adaptador.
 */
@Getter
@RequiredArgsConstructor
public enum CodigoError {

    VALIDACION(400001, "Datos inválidos", "La petición tiene datos inválidos"),
    NO_ENCONTRADO(404001, "Recurso no encontrado", "No existe el recurso solicitado"),
    DUPLICADO(409001, "Documento duplicado", "Ya existe un registro con los mismos datos únicos"),
    CONFLICTO_VERSION(409002, "Conflicto de versión", "El registro fue modificado por otra petición. Vuelva a leerlo");

    private final int codigo;
    private final String titulo;
    private final String mensaje;
}
