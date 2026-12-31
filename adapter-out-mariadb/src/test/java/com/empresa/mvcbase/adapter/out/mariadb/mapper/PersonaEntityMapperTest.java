package com.empresa.mvcbase.adapter.out.mariadb.mapper;

import static com.empresa.mvcbase.adapter.out.mariadb.PersonaEntityDatos.entidadGuardada;
import static com.empresa.mvcbase.application.PersonaDatos.personaGuardada;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.empresa.mvcbase.adapter.out.mariadb.entity.PersonaEntity;
import com.empresa.mvcbase.application.PersonaDatos;
import com.empresa.mvcbase.domain.model.TipoDocumento;

class PersonaEntityMapperTest {

    private final PersonaEntityMapper mapper = new PersonaEntityMapperImpl();

    @Test
    void aDominio_copiaTodosLosDatos() {
        assertThat(mapper.aDominio(entidadGuardada(7L, 3L))).isEqualTo(personaGuardada(7L, 3L));
    }

    @Test
    void aEntidad_noCopiaLoQueAsignaElSistema() {
        // given
        var persona = personaGuardada(7L, 3L);

        // when
        PersonaEntity resultado = mapper.aEntidad(persona);

        // then
        assertThat(resultado.getIdPersona()).isNull();
        assertThat(resultado.getVersion()).isNull();
        assertThat(resultado.getFechaCreacion()).isNull();
        assertThat(resultado.getFechaActualizacion()).isNull();
        assertThat(resultado.isActivo()).isTrue();
        assertThat(resultado.getNumeroDocumento()).isEqualTo("45678912");
        assertThat(resultado.getFechaNacimiento()).isEqualTo(persona.fechaNacimiento());
    }

    @Test
    void actualizar_reemplazaLosDatosYConservaLosDelSistema() {
        // given
        PersonaEntity entity = entidadGuardada(7L, 3L);
        var cambios = personaGuardada(8L, 99L).toBuilder()
                .codigoTipoDocumento(TipoDocumento.CE)
                .numeroDocumento("AB123456")
                .segundoApellido(null)
                .activo(false)
                .fechaCreacion(Instant.EPOCH)
                .fechaActualizacion(Instant.EPOCH)
                .build();

        // when
        mapper.actualizar(entity, cambios);

        // then
        assertThat(entity.getCodigoTipoDocumento()).isEqualTo(TipoDocumento.CE);
        assertThat(entity.getNumeroDocumento()).isEqualTo("AB123456");
        assertThat(entity.getSegundoApellido()).isNull();
        assertThat(entity.isActivo()).isFalse();
        assertThat(entity.getIdPersona()).isEqualTo(7L);
        assertThat(entity.getVersion()).isEqualTo(3L);
        assertThat(entity.getFechaCreacion()).isEqualTo(PersonaDatos.CREACION);
        assertThat(entity.getFechaActualizacion()).isEqualTo(PersonaDatos.ACTUALIZACION);
    }
}
