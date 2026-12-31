package com.empresa.mvcbase.model;

/** Criterios de búsqueda. Un valor nulo no filtra. */
public record ListarPersonasQuery(TipoDocumento codigoTipoDocumento, String texto, int page, int size) {
}
