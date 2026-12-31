package com.empresa.mvcbase.mapper;

import static com.empresa.mvcbase.PersonaDatos.registro;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.empresa.mvcbase.PersonaDatos;
import com.empresa.mvcbase.dto.PersonaCreateRequestDto;
import com.empresa.mvcbase.dto.PersonaPaginadoResponseDto;
import com.empresa.mvcbase.dto.PersonaResponseDto;
import com.empresa.mvcbase.dto.PersonaUpdateRequestDto;
import com.empresa.mvcbase.dto.TipoDocumentoDto;
import com.empresa.mvcbase.model.ListarPersonasQuery;
import com.empresa.mvcbase.model.Pagina;
import com.empresa.mvcbase.model.PersonaDto;
import com.empresa.mvcbase.model.TipoDocumento;

class PersonaDtoMapperTest {

    private final PersonaDtoMapper mapper = new PersonaDtoMapperImpl();

    @Test
    void aCommand_desdeCreacion_copiaTodosLosDatos() {
        // given
        PersonaCreateRequestDto dto = new PersonaCreateRequestDto()
                .codigoTipoDocumento(TipoDocumentoDto.DNI)
                .numeroDocumento("45678912")
                .nombres("María Elena")
                .primerApellido("Quispe")
                .segundoApellido("Rojas")
                .fechaNacimiento(LocalDate.of(1990, 5, 14))
                .correo("maria.quispe@example.com")
                .telefono("+51987654321");

        // when
        var resultado = mapper.aCommand(dto);

        // then
        assertThat(resultado).usingRecursiveComparison().isEqualTo(registro());
    }

    @Test
    void aCommand_desdeActualizacion_conservaLaVersionDelCliente() {
        // given
        PersonaUpdateRequestDto dto = new PersonaUpdateRequestDto()
                .codigoTipoDocumento(TipoDocumentoDto.PASAPORTE)
                .version(4L);

        // when
        var resultado = mapper.aCommand(dto);

        // then
        assertThat(resultado.codigoTipoDocumento()).isEqualTo(TipoDocumento.PASAPORTE);
        assertThat(resultado.version()).isEqualTo(4L);
    }

    @Test
    void aQuery_sinFiltros_conservaLaPaginacion() {
        assertThat(mapper.aQuery(null, null, 1, 20)).isEqualTo(new ListarPersonasQuery(null, null, 1, 20));
    }

    @Test
    void aDto_expresaLasFechasEnUtc() {
        // given
        PersonaDto persona = new PersonaEntityMapperImpl().aDto(PersonaDatos.entidadGuardada(1L, 0L));

        // when
        PersonaResponseDto resultado = mapper.aDto(persona);

        // then
        assertThat(resultado.getIdPersona()).isEqualTo(1L);
        assertThat(resultado.getFechaCreacion()).isEqualTo(OffsetDateTime.parse("2026-08-28T10:15:30Z"));
        assertThat(resultado.getFechaCreacion().getOffset().getId()).isEqualTo("Z");
    }

    @Test
    void aDto_desdeUnaPagina_copiaLaPaginacionYLosDatos() {
        // given
        Pagina<PersonaDto> pagina = Pagina
                .de(List.of(new PersonaEntityMapperImpl().aDto(PersonaDatos.entidadGuardada(1L, 0L))), 1, 2, 3);

        // when
        PersonaPaginadoResponseDto resultado = mapper.aDto(pagina);

        // then
        assertThat(resultado.getPage()).isEqualTo(1);
        assertThat(resultado.getSize()).isEqualTo(2);
        assertThat(resultado.getNumberOfElements()).isEqualTo(1);
        assertThat(resultado.getTotalPages()).isEqualTo(2);
        assertThat(resultado.getTotalElements()).isEqualTo(3L);
        assertThat(resultado.getData()).singleElement()
                .extracting(PersonaResponseDto::getNumeroDocumento).isEqualTo("45678912");
    }
}
