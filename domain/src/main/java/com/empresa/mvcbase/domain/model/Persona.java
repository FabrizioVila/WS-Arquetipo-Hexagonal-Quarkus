package com.empresa.mvcbase.domain.model;

import java.time.Instant;
import java.time.LocalDate;

import lombok.Builder;

/** Persona identificada por su documento. El identificador, la versión y las fechas los asigna la persistencia. */
@Builder(toBuilder = true)
public record Persona(Long idPersona, TipoDocumento codigoTipoDocumento, String numeroDocumento, String nombres,
        String primerApellido, String segundoApellido, LocalDate fechaNacimiento, String correo, String telefono,
        boolean activo, Long version, Instant fechaCreacion, Instant fechaActualizacion) {
}
