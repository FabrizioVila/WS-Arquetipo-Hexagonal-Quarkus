package com.empresa.mvcbase.application.model;

import java.time.LocalDate;

import com.empresa.mvcbase.domain.model.TipoDocumento;

public record ActualizarPersonaCommand(TipoDocumento codigoTipoDocumento, String numeroDocumento, String nombres,
        String primerApellido, String segundoApellido, LocalDate fechaNacimiento, String correo, String telefono,
        Long version) {
}
