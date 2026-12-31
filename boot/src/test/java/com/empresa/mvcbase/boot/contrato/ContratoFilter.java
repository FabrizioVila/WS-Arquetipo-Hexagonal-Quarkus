package com.empresa.mvcbase.boot.contrato;

import static org.assertj.core.api.Assertions.assertThat;

import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Comprueba que cada respuesta de los tests de API está declarada en el contrato y cumple su esquema. */
public final class ContratoFilter implements Filter {

    private static final JsonMapper JSON = JsonMapper.shared();

    private final Contrato contrato;

    public ContratoFilter(Contrato contrato) {
        this.contrato = contrato;
    }

    @Override
    public Response filter(FilterableRequestSpecification peticion, FilterableResponseSpecification especificacion,
            FilterContext contexto) {
        Response respuesta = contexto.next(peticion, especificacion);
        String operacion = peticion.getMethod() + " " + peticion.getUserDefinedPath();

        JsonNode declarada = contrato.respuesta(
                peticion.getMethod(), peticion.getUserDefinedPath(), respuesta.statusCode());
        assertThat(declarada.isMissingNode())
                .as("%s devolvió %d, que no está en el contrato: %s", operacion, respuesta.statusCode(),
                        respuesta.asString())
                .isFalse();
        declarada.path("headers").propertyNames().forEach(
                header -> assertThat(respuesta.header(header)).as("%s: header %s", operacion, header).isNotNull());

        if (!declarada.has("content")) {
            assertThat(respuesta.asString()).as("%s: cuerpo no declarado", operacion).isEmpty();
        } else {
            String tipo = respuesta.contentType().split(";", 2)[0];
            JsonNode representacion = declarada.path("content").path(tipo);
            assertThat(representacion.isMissingNode()).as("%s: tipo de respuesta %s", operacion, tipo).isFalse();
            String esquema = representacion.at("/schema/$ref").asString().substring(1);
            JsonNode cuerpo = JSON.readTree(respuesta.asString());
            assertThat(contrato.validar(esquema, cuerpo)).as("%s: cuerpo frente a %s", operacion, esquema).isEmpty();
            if (tipo.equals("application/problem+json")) {
                assertThat(cuerpo.path("status").asInt()).as(operacion).isEqualTo(respuesta.statusCode());
                assertThat(declarada.path("description").asString()).as(operacion)
                        .contains(cuerpo.path("code").asString());
            }
        }
        return respuesta;
    }
}
