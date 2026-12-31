package com.empresa.mvcbase.adapter.in.rest.mapper;

import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValueMappingStrategy;

import com.empresa.mvcbase.adapter.in.rest.dto.PersonaCreateRequestDto;
import com.empresa.mvcbase.adapter.in.rest.dto.PersonaPaginadoResponseDto;
import com.empresa.mvcbase.adapter.in.rest.dto.PersonaResponseDto;
import com.empresa.mvcbase.adapter.in.rest.dto.PersonaUpdateRequestDto;
import com.empresa.mvcbase.adapter.in.rest.dto.TipoDocumentoDto;
import com.empresa.mvcbase.application.model.ActualizarPersonaCommand;
import com.empresa.mvcbase.application.model.ListarPersonasQuery;
import com.empresa.mvcbase.application.model.Pagina;
import com.empresa.mvcbase.application.model.PersonaDto;
import com.empresa.mvcbase.application.model.RegistrarPersonaCommand;
import com.empresa.mvcbase.adapter.in.rest.util.FechaUtil;

/** Contrato HTTP y modelo del servicio. */
@Mapper(uses = FechaUtil.class)
public interface PersonaDtoMapper {

    RegistrarPersonaCommand aCommand(PersonaCreateRequestDto dto);

    ActualizarPersonaCommand aCommand(PersonaUpdateRequestDto dto);

    @BeanMapping(nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
    ListarPersonasQuery aQuery(TipoDocumentoDto codigoTipoDocumento, String texto, int page, int size);

    PersonaResponseDto aDto(PersonaDto persona);

    // El generador crea este método auxiliar y MapStruct lo toma por un setter
    @Mapping(target = "removeDataItem", ignore = true)
    PersonaPaginadoResponseDto aDto(Pagina<PersonaDto> pagina);
}
