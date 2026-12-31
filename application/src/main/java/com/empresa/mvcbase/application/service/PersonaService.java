package com.empresa.mvcbase.application.service;

import java.time.LocalDate;
import java.util.List;

import com.empresa.mvcbase.application.model.ActualizarPersonaCommand;
import com.empresa.mvcbase.application.model.ListarPersonasQuery;
import com.empresa.mvcbase.application.model.Pagina;
import com.empresa.mvcbase.application.model.PersonaDto;
import com.empresa.mvcbase.application.model.RegistrarPersonaCommand;
import com.empresa.mvcbase.application.port.in.PersonaUseCase;
import com.empresa.mvcbase.application.port.out.PersonaRepositoryPort;
import com.empresa.mvcbase.domain.exception.CodigoError;
import com.empresa.mvcbase.domain.exception.DetalleError;
import com.empresa.mvcbase.domain.exception.NegocioException;
import com.empresa.mvcbase.domain.model.Persona;
import com.empresa.mvcbase.domain.model.TipoDocumento;

import io.micrometer.core.instrument.MeterRegistry;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.jbosslog.JBossLog;

/**
 * El puerto guarda cada escritura de inmediato para que un conflicto en la base de datos aparezca aquí, y no al
 * confirmar la transacción, y para devolver la versión y las fechas ya actualizadas.
 */
@JBossLog
@ApplicationScoped
@RequiredArgsConstructor
public class PersonaService implements PersonaUseCase {

    private static final LocalDate FECHA_NACIMIENTO_MINIMA = LocalDate.of(1900, 1, 1);

    private final PersonaRepositoryPort personaRepository;
    private final MeterRegistry meterRegistry;

    @Override
    @Transactional
    public PersonaDto registrar(RegistrarPersonaCommand command) {
        validarDatos(command.codigoTipoDocumento(), command.numeroDocumento(), command.fechaNacimiento());
        validarDocumentoLibre(command.codigoTipoDocumento(), command.numeroDocumento(), null);

        Persona persona = personaRepository.registrar(Persona.builder()
                .codigoTipoDocumento(command.codigoTipoDocumento())
                .numeroDocumento(command.numeroDocumento())
                .nombres(command.nombres())
                .primerApellido(command.primerApellido())
                .segundoApellido(command.segundoApellido())
                .fechaNacimiento(command.fechaNacimiento())
                .correo(command.correo())
                .telefono(command.telefono())
                .activo(true)
                .build());

        meterRegistry.counter("personas.creadas").increment();
        log.infof("Persona registrada: idPersona=%d", persona.idPersona());
        return PersonaDto.de(persona);
    }

    @Override
    public PersonaDto obtenerPorId(Long idPersona) {
        return PersonaDto.de(buscarActiva(idPersona));
    }

    /** El listado y el conteo comparten la misma transacción de lectura. */
    @Override
    @Transactional
    public Pagina<PersonaDto> listar(ListarPersonasQuery query) {
        List<PersonaDto> personas = personaRepository.buscarActivas(query).stream().map(PersonaDto::de).toList();
        return Pagina.de(personas, query.page(), query.size(), personaRepository.contarActivas(query));
    }

    @Override
    @Transactional
    public PersonaDto actualizar(Long idPersona, ActualizarPersonaCommand command) {
        validarDatos(command.codigoTipoDocumento(), command.numeroDocumento(), command.fechaNacimiento());
        Persona persona = buscarActiva(idPersona);
        // La persistencia solo compara la versión que ella misma leyó, no la que envía el cliente
        if (!persona.version().equals(command.version())) {
            throw new NegocioException(CodigoError.CONFLICTO_VERSION);
        }
        validarDocumentoLibre(command.codigoTipoDocumento(), command.numeroDocumento(), idPersona);

        Persona actualizada = personaRepository.actualizar(persona.toBuilder()
                .codigoTipoDocumento(command.codigoTipoDocumento())
                .numeroDocumento(command.numeroDocumento())
                .nombres(command.nombres())
                .primerApellido(command.primerApellido())
                .segundoApellido(command.segundoApellido())
                .fechaNacimiento(command.fechaNacimiento())
                .correo(command.correo())
                .telefono(command.telefono())
                .build());

        log.infof("Persona actualizada: idPersona=%d", idPersona);
        return PersonaDto.de(actualizada);
    }

    @Override
    @Transactional
    public void eliminar(Long idPersona) {
        personaRepository.actualizar(buscarActiva(idPersona).toBuilder().activo(false).build());
        log.infof("Persona eliminada: idPersona=%d", idPersona);
    }

    private Persona buscarActiva(Long idPersona) {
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
                .filter(existente -> !existente.idPersona().equals(idPropio))
                .ifPresent(existente -> {
                    throw new NegocioException(CodigoError.DUPLICADO);
                });
    }
}
