package com.empresa.mvcbase.boot.mariadb;

import static com.empresa.mvcbase.adapter.out.mariadb.PersonaEntityDatos.entidadNueva;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.empresa.mvcbase.adapter.out.mariadb.entity.PersonaEntity;
import com.empresa.mvcbase.adapter.out.mariadb.repository.PersonaRepository;
import com.empresa.mvcbase.application.model.ListarPersonasQuery;
import com.empresa.mvcbase.domain.model.TipoDocumento;

import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;

@QuarkusTest
@TestTransaction
class PersonaBusquedaTest {

    @Inject
    PersonaRepository repository;

    @Test
    void buscarActivas_sinFiltro_excluyeInactivasYOrdenaPorIdentificador() {
        cargarPersonas();

        assertThat(documentos(new ListarPersonasQuery(null, null, 0, 10))).containsExactly("10000001", "10000002",
                "CE100003");
        assertThat(repository.contarActivas(new ListarPersonasQuery(null, null, 0, 10))).isEqualTo(3);
    }

    @Test
    void buscarActivas_devuelveSoloLaPaginaPedida() {
        cargarPersonas();

        assertThat(documentos(new ListarPersonasQuery(null, null, 1, 2))).containsExactly("CE100003");
        assertThat(documentos(new ListarPersonasQuery(null, null, 2, 2))).isEmpty();
    }

    @Test
    void buscarActivas_conPaginaMuyAlta_noDesbordaElDesplazamiento() {
        cargarPersonas();

        assertThat(documentos(new ListarPersonasQuery(null, null, Integer.MAX_VALUE, 100))).isEmpty();
    }

    @Test
    void buscarActivas_porTipoDocumento_filtraYCuenta() {
        cargarPersonas();

        ListarPersonasQuery filtro = new ListarPersonasQuery(TipoDocumento.CE, null, 0, 10);

        assertThat(documentos(filtro)).containsExactly("CE100003");
        assertThat(repository.contarActivas(filtro)).isEqualTo(1);
    }

    @Test
    void buscarActivas_porTexto_buscaEnNombresYApellidosSinTildesNiMayusculas() {
        cargarPersonas();

        assertThat(documentos(new ListarPersonasQuery(null, "QUISPE", 0, 10))).containsExactly("10000001", "CE100003");
        assertThat(documentos(new ListarPersonasQuery(null, "perez", 0, 10))).containsExactly("10000002", "CE100003");
        assertThat(documentos(new ListarPersonasQuery(null, "jose perez", 0, 10))).containsExactly("10000002");
    }

    @Test
    void buscarActivas_combinaLosFiltros() {
        cargarPersonas();

        assertThat(documentos(new ListarPersonasQuery(TipoDocumento.DNI, "quispe", 0, 10))).containsExactly("10000001");
    }

    @Test
    void buscarActivas_trataComodinesYSqlComoTexto() {
        cargarPersonas();

        assertThat(documentos(new ListarPersonasQuery(null, "%", 0, 10))).isEmpty();
        assertThat(documentos(new ListarPersonasQuery(null, "_", 0, 10))).isEmpty();
        assertThat(documentos(new ListarPersonasQuery(null, "' OR '1'='1", 0, 10))).isEmpty();
    }

    // No es un @BeforeEach: @TestTransaction lo ejecutaría en otra transacción y lo revertiría
    private void cargarPersonas() {
        repository.deleteAll();
        guardar(TipoDocumento.DNI, "10000001", "María Elena", "Quispe", "Rojas", true);
        guardar(TipoDocumento.DNI, "10000002", "José", "Pérez", null, true);
        guardar(TipoDocumento.CE, "CE100003", "Ana", "Pérez", "Quispe", true);
        guardar(TipoDocumento.DNI, "10000004", "Eliminada", "Quispe", null, false);
        repository.flush();
    }

    private List<String> documentos(ListarPersonasQuery filtro) {
        return repository.buscarActivas(filtro).stream()
                .map(PersonaEntity::getNumeroDocumento)
                .toList();
    }

    private void guardar(TipoDocumento tipo, String numero, String nombres, String primerApellido,
            String segundoApellido, boolean activo) {
        PersonaEntity entity = entidadNueva(tipo, numero);
        entity.setNombres(nombres);
        entity.setPrimerApellido(primerApellido);
        entity.setSegundoApellido(segundoApellido);
        entity.setActivo(activo);
        repository.persist(entity);
    }
}
