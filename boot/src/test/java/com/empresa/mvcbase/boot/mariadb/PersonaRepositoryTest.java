package com.empresa.mvcbase.boot.mariadb;

import static com.empresa.mvcbase.adapter.out.mariadb.PersonaEntityDatos.entidadNueva;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;

import com.empresa.mvcbase.adapter.out.mariadb.entity.PersonaEntity;
import com.empresa.mvcbase.adapter.out.mariadb.repository.PersonaRepository;
import com.empresa.mvcbase.domain.model.TipoDocumento;

import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;

@QuarkusTest
@TestTransaction
class PersonaRepositoryTest {

    @Inject
    PersonaRepository repository;

    @Inject
    EntityManager entityManager;

    @Test
    void persistir_asignaIdentificadorVersionYFechas() {
        // when
        PersonaEntity entity = guardar(entidadNueva(TipoDocumento.DNI, "10000001"));

        // then
        assertThat(entity.getIdPersona()).isPositive();
        assertThat(entity.getVersion()).isZero();
        assertThat(entity.isActivo()).isTrue();
        assertThat(entity.getFechaCreacion()).isCloseTo(Instant.now(), within(1, ChronoUnit.MINUTES));
        assertThat(entity.getFechaActualizacion()).isEqualTo(entity.getFechaCreacion());
    }

    @Test
    void persistir_guardaLasFechasEnUtcYSinDesplazarElDia() {
        // given
        PersonaEntity entity = guardar(entidadNueva(TipoDocumento.DNI, "10000001"));

        // when
        Object[] fila = entityManager.createNativeQuery("""
                SELECT CAST(fecha_nacimiento AS CHAR), CAST(fecha_creacion AS CHAR)
                FROM persona WHERE id_persona = :id""", Object[].class)
                .setParameter("id", entity.getIdPersona())
                .getSingleResult();

        // then
        assertThat(fila[0]).hasToString(LocalDate.of(1990, 5, 14).toString());
        Instant guardada = Instant.parse(fila[1].toString().replace(' ', 'T') + "Z");
        assertThat(guardada).isEqualTo(entity.getFechaCreacion());
    }

    @Test
    void modificar_incrementaLaVersion() {
        // given
        PersonaEntity entity = guardar(entidadNueva(TipoDocumento.DNI, "10000001"));

        // when
        entity.setNombres("Otro nombre");
        repository.flush();

        // then
        assertThat(entity.getVersion()).isEqualTo(1L);
    }

    @Test
    void persistir_documentoRepetido_violaLaRestriccionUnica() {
        // given
        guardar(entidadNueva(TipoDocumento.DNI, "10000001"));
        PersonaEntity repetida = entidadNueva(TipoDocumento.DNI, "10000001");

        // when / then
        assertThatThrownBy(() -> repository.persistAndFlush(repetida))
                .cause()
                .isInstanceOfSatisfying(ConstraintViolationException.class, e -> assertThat(e.getKind())
                        .isEqualTo(ConstraintViolationException.ConstraintKind.UNIQUE));
        // Tras el error la sesión no es válida, y al terminar el test se volvería a sincronizar
        entityManager.clear();
    }

    @Test
    void buscarActivaPorId_noDevuelvePersonasInactivas() {
        // given
        PersonaEntity activa = guardar(entidadNueva(TipoDocumento.DNI, "10000001"));
        PersonaEntity inactiva = guardarInactiva("10000002");

        // when / then
        assertThat(repository.buscarActivaPorId(activa.getIdPersona())).contains(activa);
        assertThat(repository.buscarActivaPorId(inactiva.getIdPersona())).isEmpty();
    }

    @Test
    void buscarPorDocumento_incluyePersonasInactivasYDistingueElTipo() {
        // given
        PersonaEntity inactiva = guardarInactiva("10000001");

        // when / then
        assertThat(repository.buscarPorDocumento(TipoDocumento.DNI, "10000001")).contains(inactiva);
        assertThat(repository.buscarPorDocumento(TipoDocumento.CE, "10000001")).isEmpty();
    }

    private PersonaEntity guardar(PersonaEntity entity) {
        repository.persistAndFlush(entity);
        return entity;
    }

    private PersonaEntity guardarInactiva(String numero) {
        PersonaEntity entity = entidadNueva(TipoDocumento.DNI, numero);
        entity.setActivo(false);
        return guardar(entity);
    }
}
