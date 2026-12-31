package com.empresa.mvcbase.adapter.out.mariadb.mapper;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.empresa.mvcbase.adapter.out.mariadb.entity.PersonaEntity;
import com.empresa.mvcbase.domain.model.Persona;

/** Conversión entre el modelo de dominio y la entidad persistente. */
@Mapper
public interface PersonaEntityMapper {

    Persona aDominio(PersonaEntity entity);

    List<Persona> aDominio(List<PersonaEntity> entities);

    @Mapping(target = "idPersona", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "fechaCreacion", ignore = true)
    @Mapping(target = "fechaActualizacion", ignore = true)
    PersonaEntity aEntidad(Persona persona);

    @Mapping(target = "idPersona", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "fechaCreacion", ignore = true)
    @Mapping(target = "fechaActualizacion", ignore = true)
    void actualizar(@MappingTarget PersonaEntity entity, Persona persona);
}
