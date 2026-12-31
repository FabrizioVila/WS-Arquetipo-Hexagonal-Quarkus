package com.empresa.mvcbase.adapter.out.mariadb.repository;

import java.util.List;
import java.util.Optional;

import com.empresa.mvcbase.adapter.out.mariadb.entity.PersonaEntity;
import com.empresa.mvcbase.adapter.out.mariadb.util.SqlUtil;
import com.empresa.mvcbase.application.model.ListarPersonasQuery;
import com.empresa.mvcbase.domain.model.TipoDocumento;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.TypedQuery;

@ApplicationScoped
public class PersonaRepository implements PanacheRepository<PersonaEntity> {

    // Constantes fijas: los valores del cliente van siempre como parámetros enlazados
    private static final String DESDE_ACTIVAS = """
            FROM persona
            WHERE activo = TRUE
              AND (:tipo IS NULL OR codigo_tipo_documento = :tipo)
              AND (:texto IS NULL
                   OR CONCAT_WS(' ', nombres, primer_apellido, segundo_apellido) LIKE :texto ESCAPE '!')
            """;
    private static final String BUSCAR = "SELECT * " + DESDE_ACTIVAS
            + "ORDER BY id_persona LIMIT :limite OFFSET :salto";
    private static final String CONTAR = "SELECT COUNT(*) " + DESDE_ACTIVAS;

    public Optional<PersonaEntity> buscarActivaPorId(Long idPersona) {
        return find("idPersona = ?1 and activo = true", idPersona).firstResultOptional();
    }

    /** Incluye a las personas inactivas, porque el documento no se libera al eliminar. */
    public Optional<PersonaEntity> buscarPorDocumento(TipoDocumento codigoTipoDocumento, String numeroDocumento) {
        return find("codigoTipoDocumento = ?1 and numeroDocumento = ?2", codigoTipoDocumento, numeroDocumento)
                .firstResultOptional();
    }

    public List<PersonaEntity> buscarActivas(ListarPersonasQuery filtro) {
        return conFiltro(getEntityManager().createNativeQuery(BUSCAR, PersonaEntity.class), filtro)
                .setParameter("limite", filtro.size())
                .setParameter("salto", (long) filtro.page() * filtro.size())
                .getResultList();
    }

    public long contarActivas(ListarPersonasQuery filtro) {
        return conFiltro(getEntityManager().createNativeQuery(CONTAR, Long.class), filtro).getSingleResult();
    }

    private static <T> TypedQuery<T> conFiltro(TypedQuery<T> query, ListarPersonasQuery filtro) {
        String tipo = filtro.codigoTipoDocumento() == null ? null : filtro.codigoTipoDocumento().name();
        return query.setParameter("tipo", tipo).setParameter("texto", SqlUtil.contiene(filtro.texto()));
    }
}
