package com.empresa.mvcbase.adapter.in.rest;

import com.empresa.mvcbase.adapter.in.rest.dto.PersonaCreateRequestDto;
import com.empresa.mvcbase.adapter.in.rest.dto.PersonaUpdateRequestDto;
import com.empresa.mvcbase.adapter.in.rest.dto.TipoDocumentoDto;
import com.empresa.mvcbase.adapter.in.rest.mapper.PersonaDtoMapper;
import com.empresa.mvcbase.application.model.PersonaDto;
import com.empresa.mvcbase.adapter.in.rest.api.PersonaApi;
import com.empresa.mvcbase.application.port.in.PersonaUseCase;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import lombok.RequiredArgsConstructor;

/** Rutas, validaciones y headers obligatorios vienen de la interfaz generada desde el contrato. */
@RequiredArgsConstructor
public class PersonaResource implements PersonaApi {

    private final PersonaUseCase personaUseCase;
    private final PersonaDtoMapper personaDtoMapper;
    private final UriInfo uriInfo;

    @Override
    public Response registrarPersona(String idTransaccion, String aplicacion, String negocio, String ipUsuario,
            PersonaCreateRequestDto request) {
        PersonaDto persona = personaUseCase.registrar(personaDtoMapper.aCommand(request));
        return Response
                .created(uriInfo.getAbsolutePathBuilder().path(persona.idPersona().toString()).build())
                .entity(personaDtoMapper.aDto(persona))
                .build();
    }

    @Override
    public Response obtenerPersona(String idTransaccion, String aplicacion, String negocio, String ipUsuario,
            Long idPersona) {
        return Response.ok(personaDtoMapper.aDto(personaUseCase.obtenerPorId(idPersona))).build();
    }

    @Override
    public Response listarPersona(String idTransaccion, String aplicacion, String negocio, String ipUsuario,
            Integer page, Integer size, TipoDocumentoDto codigoTipoDocumento, String texto) {
        return Response.ok(personaDtoMapper.aDto(
                personaUseCase.listar(personaDtoMapper.aQuery(codigoTipoDocumento, texto, page, size)))).build();
    }

    @Override
    public Response actualizarPersona(String idTransaccion, String aplicacion, String negocio, String ipUsuario,
            Long idPersona, PersonaUpdateRequestDto request) {
        PersonaDto persona = personaUseCase.actualizar(idPersona, personaDtoMapper.aCommand(request));
        return Response.ok(personaDtoMapper.aDto(persona)).build();
    }

    @Override
    public Response eliminarPersona(String idTransaccion, String aplicacion, String negocio, String ipUsuario,
            Long idPersona) {
        personaUseCase.eliminar(idPersona);
        return Response.noContent().build();
    }
}
