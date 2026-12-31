package com.empresa.mvcbase.boot.config;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.empresa.mvcbase.boot.contrato.Contrato;

import io.quarkus.test.junit.QuarkusTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.dataformat.yaml.YAMLMapper;

@QuarkusTest
class PlataformaTest {

    @Test
    void openapi_publicaElContratoYNoUnoDeducidoDelCodigo() {
        // when
        JsonNode publicado = new YAMLMapper().readTree(given().get("/q/openapi").asString());

        // then
        Set<String> rutas = new HashSet<>();
        for (String archivo : Contrato.archivos()) {
            JsonNode contrato = new Contrato(archivo).raiz();
            assertThat(publicado.at("/servers/0/url").asString()).isEqualTo(contrato.at("/servers/0/url").asString());
            contrato.path("paths").properties().forEach(ruta -> {
                rutas.add(ruta.getKey());
                assertThat(publicado.path("paths").path(ruta.getKey())).isEqualTo(ruta.getValue());
            });
            contrato.path("components").properties().forEach(seccion -> assertThat(
                    publicado.path("components").path(seccion.getKey()).propertyNames())
                    .containsAll(seccion.getValue().propertyNames()));
        }
        assertThat(publicado.path("paths").propertyNames()).containsExactlyInAnyOrderElementsOf(rutas);
    }

    @Test
    void salud_incluyeLaBaseDeDatosEnReadiness() {
        given().get("/q/health/ready").then().statusCode(200)
                .body("status", equalTo("UP"))
                .body("checks.name", hasItem(containsString("Database")));
        given().get("/q/health/live").then().statusCode(200);
    }

    @Test
    void metricas_sePublicanEnFormatoPrometheus() {
        given().get("/q/metrics").then().statusCode(200).body(containsString("jvm_memory_used_bytes"));
    }
}
