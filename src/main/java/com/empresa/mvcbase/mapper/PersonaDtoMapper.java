package com.empresa.mvcbase.mapper;

import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValueMappingStrategy;

import com.empresa.mvcbase.dto.PersonaCreateRequestDto;
import com.empresa.mvcbase.dto.PersonaPaginadoResponseDto;
import com.empresa.mvcbase.dto.PersonaResponseDto;
import com.empresa.mvcbase.dto.PersonaUpdateRequestDto;
import com.empresa.mvcbase.dto.TipoDocumentoDto;
import com.empresa.mvcbase.model.ActualizarPersonaCommand;
import com.empresa.mvcbase.model.ListarPersonasQuery;
import com.empresa.mvcbase.model.Pagina;
import com.empresa.mvcbase.model.PersonaDto;
import com.empresa.mvcbase.model.RegistrarPersonaCommand;
import com.empresa.mvcbase.util.FechaUtil;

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
