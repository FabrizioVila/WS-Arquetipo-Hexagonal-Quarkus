package com.empresa.mvcbase.application;

import java.time.Instant;
import java.time.LocalDate;

import com.empresa.mvcbase.application.model.ActualizarPersonaCommand;
import com.empresa.mvcbase.application.model.RegistrarPersonaCommand;
import com.empresa.mvcbase.domain.model.Persona;
import com.empresa.mvcbase.domain.model.TipoDocumento;

/** Datos ficticios compartidos por los tests de persona. */
public final class PersonaDatos {

    public static final Instant CREACION = Instant.parse("2026-08-28T10:15:30Z");
    public static final Instant ACTUALIZACION = Instant.parse("2026-08-29T16:40:05Z");

    private PersonaDatos() {
    }

    /** Persona tal como llega del cliente: sin los datos que asigna el sistema. */
    public static RegistrarPersonaCommand registro() {
        return registro("45678912", LocalDate.of(1990, 5, 14));
    }

    public static RegistrarPersonaCommand registro(String numero, LocalDate nacimiento) {
        return new RegistrarPersonaCommand(TipoDocumento.DNI, numero, "María Elena", "Quispe", "Rojas",
                nacimiento, "maria.quispe@example.com", "+51987654321");
    }

    public static ActualizarPersonaCommand actualizacion(String nombres, String numero, long version) {
        var datos = registro();
        return new ActualizarPersonaCommand(datos.codigoTipoDocumento(), numero, nombres, datos.primerApellido(),
                datos.segundoApellido(), datos.fechaNacimiento(), datos.correo(), datos.telefono(), version);
    }

    /** Persona activa, como si ya estuviera en la base de datos. */
    public static Persona personaGuardada(Long idPersona, Long version) {
        var datos = registro();
        return new Persona(idPersona, datos.codigoTipoDocumento(), datos.numeroDocumento(), datos.nombres(),
                datos.primerApellido(), datos.segundoApellido(), datos.fechaNacimiento(), datos.correo(),
                datos.telefono(), true, version, CREACION, ACTUALIZACION);
    }
}
