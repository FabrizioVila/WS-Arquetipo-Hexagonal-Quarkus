package com.empresa.mvcbase.application.port.in;

import com.empresa.mvcbase.application.model.ActualizarPersonaCommand;
import com.empresa.mvcbase.application.model.ListarPersonasQuery;
import com.empresa.mvcbase.application.model.Pagina;
import com.empresa.mvcbase.application.model.PersonaDto;
import com.empresa.mvcbase.application.model.RegistrarPersonaCommand;

/** Operaciones sobre personas que ofrece la aplicación a sus adaptadores de entrada. */
public interface PersonaUseCase {

    PersonaDto registrar(RegistrarPersonaCommand command);

    PersonaDto obtenerPorId(Long idPersona);

    Pagina<PersonaDto> listar(ListarPersonasQuery query);

    PersonaDto actualizar(Long idPersona, ActualizarPersonaCommand command);

    void eliminar(Long idPersona);
}
