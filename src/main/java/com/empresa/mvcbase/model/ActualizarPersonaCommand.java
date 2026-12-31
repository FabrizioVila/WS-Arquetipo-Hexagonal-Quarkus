package com.empresa.mvcbase.model;

import java.time.LocalDate;

public record ActualizarPersonaCommand(TipoDocumento codigoTipoDocumento, String numeroDocumento, String nombres,
        String primerApellido, String segundoApellido, LocalDate fechaNacimiento, String correo, String telefono,
        Long version) {
}
