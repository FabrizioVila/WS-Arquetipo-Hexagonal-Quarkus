package com.empresa.mvcbase.service;

import static com.empresa.mvcbase.PersonaDatos.actualizacion;
import static com.empresa.mvcbase.PersonaDatos.entidadGuardada;
import static com.empresa.mvcbase.PersonaDatos.registro;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.assertj.core.api.AbstractThrowableAssert;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.empresa.mvcbase.entity.PersonaEntity;
import com.empresa.mvcbase.exception.CodigoError;
import com.empresa.mvcbase.exception.DetalleError;
import com.empresa.mvcbase.exception.NegocioException;
import com.empresa.mvcbase.mapper.PersonaEntityMapperImpl;
import com.empresa.mvcbase.model.ListarPersonasQuery;
import com.empresa.mvcbase.model.Pagina;
import com.empresa.mvcbase.model.PersonaDto;
import com.empresa.mvcbase.model.TipoDocumento;
import com.empresa.mvcbase.repository.PersonaRepository;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

@ExtendWith(MockitoExtension.class)
class PersonaServiceTest {

    private static final Long ID = 7L;

    @Mock
    private PersonaRepository personaRepository;

    private final MeterRegistry meterRegistry = new SimpleMeterRegistry();

    private PersonaService service;

    @BeforeEach
    void setUp() {
        service = new PersonaService(
                personaRepository, new PersonaEntityMapperImpl(), meterRegistry);
    }

    @Test
    void registrar_conDatosValidos_guardaYCuentaLaPersona() {
        // given
        when(personaRepository.buscarPorDocumento(TipoDocumento.DNI, "45678912")).thenReturn(Optional.empty());
        doAnswer(invocacion -> {
            invocacion.getArgument(0, PersonaEntity.class).setIdPersona(ID);
            return null;
        }).when(personaRepository).persistAndFlush(any(PersonaEntity.class));

        // when
        PersonaDto resultado = service.registrar(registro());

        // then
        assertThat(resultado.idPersona()).isEqualTo(ID);
        assertThat(resultado.nombres()).isEqualTo("María Elena");
        assertThat(personasCreadas()).isEqualTo(1);
    }

    @Test
    void registrar_conDocumentoExistente_lanzaDuplicado() {
        // given
        when(personaRepository.buscarPorDocumento(TipoDocumento.DNI, "45678912"))
                .thenReturn(Optional.of(entidadGuardada(ID, 0L)));

        // when / then
        assertError(() -> service.registrar(registro()), CodigoError.DUPLICADO);
        verify(personaRepository, never()).persistAndFlush(any());
        assertThat(personasCreadas()).isZero();
    }

    @Test
    void registrar_conNumeroQueNoCorrespondeAlTipo_lanzaValidacionConElCampo() {
        // given
        var persona = registro("AB123456", registro().fechaNacimiento());

        // when / then
        assertError(() -> service.registrar(persona), CodigoError.VALIDACION)
                .extracting(e -> ((NegocioException) e).getDetalles())
                .asInstanceOf(InstanceOfAssertFactories.list(DetalleError.class))
                .extracting(DetalleError::campo)
                .containsExactly("numeroDocumento");
        verify(personaRepository, never()).persistAndFlush(any());
    }

    @Test
    void registrar_conFechaDeNacimientoAnteriorA1900_lanzaValidacion() {
        var persona = registro("45678912", LocalDate.of(1899, 12, 31));

        assertError(() -> service.registrar(persona), CodigoError.VALIDACION);
    }

    @Test
    void obtener_personaActiva_devuelveSusDatos() {
        // given
        when(personaRepository.buscarActivaPorId(ID)).thenReturn(Optional.of(entidadGuardada(ID, 2L)));

        // when
        PersonaDto resultado = service.obtenerPorId(ID);

        // then
        assertThat(resultado.idPersona()).isEqualTo(ID);
        assertThat(resultado.version()).isEqualTo(2L);
    }

    @Test
    void obtener_personaInexistente_lanzaNoEncontrado() {
        // given
        when(personaRepository.buscarActivaPorId(ID)).thenReturn(Optional.empty());

        // when / then
        assertError(() -> service.obtenerPorId(ID), CodigoError.NO_ENCONTRADO);
    }

    @Test
    void listar_devuelveLaPaginaConSusTotales() {
        // given
        var filtro = new ListarPersonasQuery(TipoDocumento.DNI, "quispe", 1, 2);
        when(personaRepository.buscarActivas(filtro)).thenReturn(List.of(entidadGuardada(ID, 0L)));
        when(personaRepository.contarActivas(filtro)).thenReturn(3L);

        // when
        Pagina<PersonaDto> resultado = service.listar(filtro);

        // then
        assertThat(resultado.data()).singleElement().extracting(PersonaDto::idPersona).isEqualTo(ID);
        assertThat(resultado.totalElements()).isEqualTo(3);
        assertThat(resultado.totalPages()).isEqualTo(2);
    }

    @Test
    void actualizar_conVersionActual_aplicaLosCambios() {
        // given
        PersonaEntity entity = entidadGuardada(ID, 2L);
        when(personaRepository.buscarActivaPorId(ID)).thenReturn(Optional.of(entity));
        when(personaRepository.buscarPorDocumento(TipoDocumento.DNI, "45678912")).thenReturn(Optional.of(entity));
        var cambios = actualizacion("María", "45678912", 2L);

        // when
        PersonaDto resultado = service.actualizar(ID, cambios);

        // then
        assertThat(resultado.nombres()).isEqualTo("María");
        verify(personaRepository).flush();
    }

    @Test
    void actualizar_personaInexistente_lanzaNoEncontrado() {
        // given
        when(personaRepository.buscarActivaPorId(ID)).thenReturn(Optional.empty());

        // when / then
        assertError(() -> service.actualizar(ID, actualizacion("María", "45678912", 0L)),
                CodigoError.NO_ENCONTRADO);
    }

    @Test
    void actualizar_conVersionAntigua_lanzaConflictoYNoModifica() {
        // given
        PersonaEntity entity = entidadGuardada(ID, 2L);
        when(personaRepository.buscarActivaPorId(ID)).thenReturn(Optional.of(entity));
        var cambios = actualizacion("María", "45678912", 1L);

        // when / then
        assertError(() -> service.actualizar(ID, cambios), CodigoError.CONFLICTO_VERSION);
        assertThat(entity.getNombres()).isEqualTo("María Elena");
    }

    @Test
    void actualizar_conDocumentoDeOtraPersona_lanzaDuplicadoYNoModifica() {
        // given
        PersonaEntity entity = entidadGuardada(ID, 0L);
        when(personaRepository.buscarActivaPorId(ID)).thenReturn(Optional.of(entity));
        when(personaRepository.buscarPorDocumento(TipoDocumento.DNI, "11112222"))
                .thenReturn(Optional.of(entidadGuardada(8L, 0L)));
        var cambios = actualizacion("María", "11112222", 0L);

        // when / then
        assertError(() -> service.actualizar(ID, cambios), CodigoError.DUPLICADO);
        assertThat(entity.getNumeroDocumento()).isEqualTo("45678912");
    }

    @Test
    void actualizar_conNumeroQueNoCorrespondeAlTipo_lanzaValidacion() {
        var cambios = actualizacion("María", "AB123456", 0L);

        assertError(() -> service.actualizar(ID, cambios), CodigoError.VALIDACION);
    }

    @Test
    void eliminar_personaActiva_laDesactivaSinBorrarla() {
        // given
        PersonaEntity entity = entidadGuardada(ID, 0L);
        when(personaRepository.buscarActivaPorId(ID)).thenReturn(Optional.of(entity));

        // when
        service.eliminar(ID);

        // then
        assertThat(entity.isActivo()).isFalse();
        verify(personaRepository).flush();
        verify(personaRepository, never()).delete(any());
    }

    @Test
    void eliminar_personaInexistenteOYaEliminada_lanzaNoEncontrado() {
        // given
        when(personaRepository.buscarActivaPorId(ID)).thenReturn(Optional.empty());

        // when / then
        assertError(() -> service.eliminar(ID), CodigoError.NO_ENCONTRADO);
    }

    private double personasCreadas() {
        return meterRegistry.find("personas.creadas").counters().stream().mapToDouble(c -> c.count()).sum();
    }

    private static AbstractThrowableAssert<?, ? extends Throwable> assertError(
            ThrowingCallable accion, CodigoError esperado) {
        return assertThatThrownBy(accion)
                .isInstanceOf(NegocioException.class)
                .hasFieldOrPropertyWithValue("codigoError", esperado);
    }
}
