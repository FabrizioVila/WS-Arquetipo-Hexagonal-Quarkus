package com.empresa.mvcbase.application.port.out;

import java.util.List;
import java.util.Optional;

import com.empresa.mvcbase.application.model.ListarPersonasQuery;
import com.empresa.mvcbase.domain.model.Persona;
import com.empresa.mvcbase.domain.model.TipoDocumento;

/**
 * Persistencia de personas. Un documento repetido o una modificación simultánea se comunican con
 * {@code NegocioException}, y cualquier otro fallo, con {@code ErrorPersistenciaException}.
 * <p>
 * Las escrituras necesitan la transacción que abre el servicio, la misma en la que se leyó a la persona. Sin ella no se
 * detectaría que otra petición la modificó entre la lectura y la escritura.
 */
public interface PersonaRepositoryPort {

    /** Guarda de inmediato y devuelve a la persona con el identificador, la versión y las fechas asignados. */
    Persona registrar(Persona persona);

    /** Guarda de inmediato y devuelve a la persona con la versión y las fechas actualizadas. */
    Persona actualizar(Persona persona);

    Optional<Persona> buscarActivaPorId(Long idPersona);

    /** Incluye a las personas inactivas, porque el documento no se libera al eliminar. */
    Optional<Persona> buscarPorDocumento(TipoDocumento codigoTipoDocumento, String numeroDocumento);

    List<Persona> buscarActivas(ListarPersonasQuery filtro);

    long contarActivas(ListarPersonasQuery filtro);
}
