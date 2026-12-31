package com.empresa.mvcbase.mapper;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.empresa.mvcbase.entity.PersonaEntity;
import com.empresa.mvcbase.model.ActualizarPersonaCommand;
import com.empresa.mvcbase.model.PersonaDto;
import com.empresa.mvcbase.model.RegistrarPersonaCommand;

/** Conversión entre comandos, entidad persistente y resultado del servicio. */
@Mapper
public interface PersonaEntityMapper {

    PersonaDto aDto(PersonaEntity entity);

    List<PersonaDto> aDto(List<PersonaEntity> entities);

    @Mapping(target = "idPersona", ignore = true)
    @Mapping(target = "activo", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "fechaCreacion", ignore = true)
    @Mapping(target = "fechaActualizacion", ignore = true)
    PersonaEntity aEntidad(RegistrarPersonaCommand command);

    @Mapping(target = "idPersona", ignore = true)
    @Mapping(target = "activo", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "fechaCreacion", ignore = true)
    @Mapping(target = "fechaActualizacion", ignore = true)
    void actualizar(@MappingTarget PersonaEntity entity, ActualizarPersonaCommand command);
}
