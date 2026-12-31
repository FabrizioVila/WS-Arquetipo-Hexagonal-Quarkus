package com.empresa.mvcbase.adapter.out.mariadb;

import com.empresa.mvcbase.adapter.out.mariadb.entity.PersonaEntity;
import com.empresa.mvcbase.application.PersonaDatos;
import com.empresa.mvcbase.domain.model.TipoDocumento;

/** Entidades ficticias compartidas por los tests, con los mismos datos que {@link PersonaDatos}. */
public final class PersonaEntityDatos {

    private PersonaEntityDatos() {
    }

    /** Entidad sin guardar. */
    public static PersonaEntity entidadNueva(TipoDocumento tipo, String numero) {
        var datos = PersonaDatos.registro();
        PersonaEntity entity = new PersonaEntity();
        entity.setCodigoTipoDocumento(tipo);
        entity.setNumeroDocumento(numero);
        entity.setNombres(datos.nombres());
        entity.setPrimerApellido(datos.primerApellido());
        entity.setSegundoApellido(datos.segundoApellido());
        entity.setFechaNacimiento(datos.fechaNacimiento());
        entity.setCorreo(datos.correo());
        entity.setTelefono(datos.telefono());
        return entity;
    }

    /** Entidad como si ya estuviera en la base de datos. */
    public static PersonaEntity entidadGuardada(Long idPersona, Long version) {
        var datos = PersonaDatos.registro();
        PersonaEntity entity = entidadNueva(datos.codigoTipoDocumento(), datos.numeroDocumento());
        entity.setIdPersona(idPersona);
        entity.setVersion(version);
        entity.setFechaCreacion(PersonaDatos.CREACION);
        entity.setFechaActualizacion(PersonaDatos.ACTUALIZACION);
        return entity;
    }
}
