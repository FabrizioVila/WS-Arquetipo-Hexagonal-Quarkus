package com.empresa.mvcbase.service;

import java.time.LocalDate;
import java.util.List;

import com.empresa.mvcbase.entity.PersonaEntity;
import com.empresa.mvcbase.exception.CodigoError;
import com.empresa.mvcbase.exception.DetalleError;
import com.empresa.mvcbase.exception.NegocioException;
import com.empresa.mvcbase.mapper.PersonaEntityMapper;
import com.empresa.mvcbase.model.ActualizarPersonaCommand;
import com.empresa.mvcbase.model.ListarPersonasQuery;
import com.empresa.mvcbase.model.Pagina;
import com.empresa.mvcbase.model.PersonaDto;
import com.empresa.mvcbase.model.RegistrarPersonaCommand;
import com.empresa.mvcbase.model.TipoDocumento;
import com.empresa.mvcbase.repository.PersonaRepository;

import io.micrometer.core.instrument.MeterRegistry;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.jbosslog.JBossLog;

/**
 * Cada escritura hace flush para que un conflicto en la base de datos aparezca aquí, y no al confirmar la transacción,
 * y para devolver la versión y las fechas ya actualizadas.
 */
@JBossLog
@ApplicationScoped
@RequiredArgsConstructor
public class PersonaService {

    private static final LocalDate FECHA_NACIMIENTO_MINIMA = LocalDate.of(1900, 1, 1);

    private final PersonaRepository personaRepository;
    private final PersonaEntityMapper personaEntityMapper;
    private final MeterRegistry meterRegistry;

    @Transactional
    public PersonaDto registrar(RegistrarPersonaCommand command) {
        validarDatos(command.codigoTipoDocumento(), command.numeroDocumento(), command.fechaNacimiento());
        validarDocumentoLibre(command.codigoTipoDocumento(), command.numeroDocumento(), null);

        PersonaEntity entity = personaEntityMapper.aEntidad(command);
        personaRepository.persistAndFlush(entity);

        meterRegistry.counter("personas.creadas").increment();
        log.infof("Persona registrada: idPersona=%d", entity.getIdPersona());
        return personaEntityMapper.aDto(entity);
    }

    public PersonaDto obtenerPorId(Long idPersona) {
        return personaEntityMapper.aDto(buscarActiva(idPersona));
    }

    /** El listado y el conteo comparten la misma transacción de lectura. */
    @Transactional
    public Pagina<PersonaDto> listar(ListarPersonasQuery query) {
        List<PersonaDto> personas = personaEntityMapper.aDto(personaRepository.buscarActivas(query));
        return Pagina.de(personas, query.page(), query.size(), personaRepository.contarActivas(query));
    }

    @Transactional
    public PersonaDto actualizar(Long idPersona, ActualizarPersonaCommand command) {
        validarDatos(command.codigoTipoDocumento(), command.numeroDocumento(), command.fechaNacimiento());
        PersonaEntity entity = buscarActiva(idPersona);
        // Hibernate solo compara la versión que él mismo leyó, no la que envía el cliente
        if (!entity.getVersion().equals(command.version())) {
            throw new NegocioException(CodigoError.CONFLICTO_VERSION);
        }
        validarDocumentoLibre(command.codigoTipoDocumento(), command.numeroDocumento(), idPersona);

        personaEntityMapper.actualizar(entity, command);
        personaRepository.flush();

        log.infof("Persona actualizada: idPersona=%d", idPersona);
        return personaEntityMapper.aDto(entity);
    }

    @Transactional
    public void eliminar(Long idPersona) {
        PersonaEntity entity = buscarActiva(idPersona);
        entity.setActivo(false);
        personaRepository.flush();
        log.infof("Persona eliminada: idPersona=%d", idPersona);
    }

    private PersonaEntity buscarActiva(Long idPersona) {
        return personaRepository.buscarActivaPorId(idPersona)
                .orElseThrow(() -> new NegocioException(CodigoError.NO_ENCONTRADO, "No existe la persona solicitada"));
    }

    /** Reglas que también deben cumplirse al invocar el servicio directamente. */
    private void validarDatos(TipoDocumento tipo, String numero, LocalDate fechaNacimiento) {
        if (!tipo.admite(numero)) {
            throw datoInvalido("numeroDocumento", "no tiene el formato del tipo de documento");
        }
        if (fechaNacimiento.isBefore(FECHA_NACIMIENTO_MINIMA)) {
            throw datoInvalido("fechaNacimiento", "debe ser igual o posterior a " + FECHA_NACIMIENTO_MINIMA);
        }
    }

    private static NegocioException datoInvalido(String campo, String mensaje) {
        return new NegocioException(CodigoError.VALIDACION, CodigoError.VALIDACION.getMensaje(),
                new DetalleError(campo, mensaje));
    }

    /** {@code idPropio} es la persona que se está actualizando, o nulo al registrar. */
    private void validarDocumentoLibre(TipoDocumento tipo, String numero, Long idPropio) {
        personaRepository.buscarPorDocumento(tipo, numero)
                .filter(existente -> !existente.getIdPersona().equals(idPropio))
                .ifPresent(existente -> {
                    throw new NegocioException(CodigoError.DUPLICADO);
                });
    }
}
