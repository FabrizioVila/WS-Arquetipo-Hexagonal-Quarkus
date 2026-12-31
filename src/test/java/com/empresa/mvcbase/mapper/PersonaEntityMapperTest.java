package com.empresa.mvcbase.mapper;

import static com.empresa.mvcbase.PersonaDatos.entidadGuardada;
import static com.empresa.mvcbase.PersonaDatos.registro;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.empresa.mvcbase.PersonaDatos;
import com.empresa.mvcbase.entity.PersonaEntity;
import com.empresa.mvcbase.model.ActualizarPersonaCommand;
import com.empresa.mvcbase.model.TipoDocumento;

class PersonaEntityMapperTest {

    private final PersonaEntityMapper mapper = new PersonaEntityMapperImpl();

    @Test
    void aDto_copiaTodosLosDatos() {
        // given
        PersonaEntity entity = entidadGuardada(7L, 3L);

        // when
        var resultado = mapper.aDto(entity);

        // then
        assertThat(resultado.idPersona()).isEqualTo(7L);
        assertThat(resultado.version()).isEqualTo(3L);
        assertThat(resultado.fechaCreacion()).isEqualTo(PersonaDatos.CREACION);
        assertThat(resultado.fechaActualizacion()).isEqualTo(PersonaDatos.ACTUALIZACION);
        assertThat(resultado).usingRecursiveComparison().comparingOnlyFields("codigoTipoDocumento", "numeroDocumento",
                "nombres", "primerApellido", "segundoApellido", "fechaNacimiento", "correo", "telefono")
                .isEqualTo(registro());
    }

    @Test
    void aEntidad_noCopiaLoQueAsignaElSistema() {
        // given
        var persona = registro();

        // when
        PersonaEntity resultado = mapper.aEntidad(persona);

        // then
        assertThat(resultado.getIdPersona()).isNull();
        assertThat(resultado.getVersion()).isNull();
        assertThat(resultado.getFechaCreacion()).isNull();
        assertThat(resultado.isActivo()).isTrue();
        assertThat(resultado.getNumeroDocumento()).isEqualTo("45678912");
        assertThat(resultado.getFechaNacimiento()).isEqualTo(persona.fechaNacimiento());
    }

    @Test
    void actualizar_reemplazaLosDatosYConservaLosDelSistema() {
        // given
        PersonaEntity entity = entidadGuardada(7L, 3L);
        var datos = registro();
        var cambios = new ActualizarPersonaCommand(TipoDocumento.CE, "AB123456", datos.nombres(),
                datos.primerApellido(), null, datos.fechaNacimiento(), datos.correo(), datos.telefono(), 99L);

        // when
        mapper.actualizar(entity, cambios);

        // then
        assertThat(entity.getCodigoTipoDocumento()).isEqualTo(TipoDocumento.CE);
        assertThat(entity.getNumeroDocumento()).isEqualTo("AB123456");
        assertThat(entity.getSegundoApellido()).isNull();
        assertThat(entity.getIdPersona()).isEqualTo(7L);
        assertThat(entity.getVersion()).isEqualTo(3L);
        assertThat(entity.getFechaCreacion()).isEqualTo(PersonaDatos.CREACION);
    }
}
