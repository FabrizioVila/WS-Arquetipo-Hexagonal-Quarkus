package com.empresa.mvcbase.application.model;

import java.time.Instant;
import java.time.LocalDate;

import com.empresa.mvcbase.domain.model.Persona;
import com.empresa.mvcbase.domain.model.TipoDocumento;

public record PersonaDto(Long idPersona, TipoDocumento codigoTipoDocumento, String numeroDocumento, String nombres,
        String primerApellido, String segundoApellido, LocalDate fechaNacimiento, String correo, String telefono,
        Long version, Instant fechaCreacion, Instant fechaActualizacion) {

    public static PersonaDto de(Persona persona) {
        return new PersonaDto(persona.idPersona(), persona.codigoTipoDocumento(), persona.numeroDocumento(),
                persona.nombres(), persona.primerApellido(), persona.segundoApellido(), persona.fechaNacimiento(),
                persona.correo(), persona.telefono(), persona.version(), persona.fechaCreacion(),
                persona.fechaActualizacion());
    }
}
