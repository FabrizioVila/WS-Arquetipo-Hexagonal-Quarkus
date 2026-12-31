package com.empresa.mvcbase.model;

import java.time.Instant;
import java.time.LocalDate;

public record PersonaDto(Long idPersona, TipoDocumento codigoTipoDocumento, String numeroDocumento, String nombres,
        String primerApellido, String segundoApellido, LocalDate fechaNacimiento, String correo, String telefono,
        Long version, Instant fechaCreacion, Instant fechaActualizacion) {
}
