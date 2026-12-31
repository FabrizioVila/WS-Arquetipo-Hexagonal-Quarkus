package com.empresa.mvcbase.application.model;

import com.empresa.mvcbase.domain.model.TipoDocumento;

/** Criterios de búsqueda. Un valor nulo no filtra. */
public record ListarPersonasQuery(TipoDocumento codigoTipoDocumento, String texto, int page, int size) {
}
