package com.empresa.mvcbase.adapter.out.mariadb;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.ConstraintViolationException.ConstraintKind;
import org.hibernate.exception.SnapshotIsolationException;

import com.empresa.mvcbase.adapter.out.mariadb.entity.PersonaEntity;
import com.empresa.mvcbase.adapter.out.mariadb.mapper.PersonaEntityMapper;
import com.empresa.mvcbase.adapter.out.mariadb.repository.PersonaRepository;
import com.empresa.mvcbase.application.exception.ErrorPersistenciaException;
import com.empresa.mvcbase.application.model.ListarPersonasQuery;
import com.empresa.mvcbase.application.port.out.PersonaRepositoryPort;
import com.empresa.mvcbase.domain.exception.CodigoError;
import com.empresa.mvcbase.domain.exception.NegocioException;
import com.empresa.mvcbase.domain.model.Persona;
import com.empresa.mvcbase.domain.model.TipoDocumento;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.PersistenceException;
import lombok.RequiredArgsConstructor;

/** Convierte entre dominio y entidades, y traduce los errores de Hibernate a los que declara el puerto. */
@ApplicationScoped
@RequiredArgsConstructor
public class PersonaPersistenceAdapter implements PersonaRepositoryPort {

    private final PersonaRepository personaRepository;
    private final PersonaEntityMapper personaEntityMapper;

    @Override
    public Persona registrar(Persona persona) {
        return traduciendoErrores(() -> {
            PersonaEntity entity = personaEntityMapper.aEntidad(persona);
            personaRepository.persistAndFlush(entity);
            return personaEntityMapper.aDominio(entity);
        });
    }

    @Override
    public Persona actualizar(Persona persona) {
        return traduciendoErrores(() -> {
            // En la transacción del servicio devuelve la entidad ya leída, con la versión que Hibernate va a comparar
            PersonaEntity entity = personaRepository.findById(persona.idPersona());
            personaEntityMapper.actualizar(entity, persona);
            personaRepository.flush();
            return personaEntityMapper.aDominio(entity);
        });
    }

    @Override
    public Optional<Persona> buscarActivaPorId(Long idPersona) {
        return traduciendoErrores(
                () -> personaRepository.buscarActivaPorId(idPersona).map(personaEntityMapper::aDominio));
    }

    @Override
    public Optional<Persona> buscarPorDocumento(TipoDocumento codigoTipoDocumento, String numeroDocumento) {
        return traduciendoErrores(() -> personaRepository.buscarPorDocumento(codigoTipoDocumento, numeroDocumento)
                .map(personaEntityMapper::aDominio));
    }

    @Override
    public List<Persona> buscarActivas(ListarPersonasQuery filtro) {
        return traduciendoErrores(() -> personaEntityMapper.aDominio(personaRepository.buscarActivas(filtro)));
    }

    @Override
    public long contarActivas(ListarPersonasQuery filtro) {
        return traduciendoErrores(() -> personaRepository.contarActivas(filtro));
    }

    private static <T> T traduciendoErrores(Supplier<T> operacion) {
        try {
            return operacion.get();
        } catch (PersistenceException exception) {
            throw traducir(exception);
        }
    }

    /** Los conflictos entre peticiones simultáneas solo los detecta la base de datos. */
    private static RuntimeException traducir(PersistenceException exception) {
        // Según la operación, Hibernate lanza la excepción directamente o envuelta
        for (Throwable causa = exception; causa != null; causa = causa.getCause()) {
            if (causa instanceof ConstraintViolationException violacion
                    && violacion.getKind() == ConstraintKind.UNIQUE) {
                return new NegocioException(CodigoError.DUPLICADO);
            }
            // SnapshotIsolation: MariaDB 11.6+ rechaza la escritura antes de que Hibernate compare la versión
            if (causa instanceof OptimisticLockException || causa instanceof SnapshotIsolationException) {
                return new NegocioException(CodigoError.CONFLICTO_VERSION);
            }
        }
        return new ErrorPersistenciaException(exception);
    }
}
