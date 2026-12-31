package com.empresa.mvcbase.boot.contrato;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.Stream;

import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import tools.jackson.databind.JsonNode;

/** Convenciones que cumplen todos los contratos, también los que se añadan después. */
class ContratoOpenApiTest {

    private static final List<String> HEADERS = List.of("idTransaccion", "aplicacion", "negocio", "ipUsuario");

    static List<String> contratos() {
        return Contrato.archivos();
    }

    @ParameterizedTest
    @MethodSource("contratos")
    void ejemplosDeCuerposYRespuestas_cumplenSuEsquema(String archivo) {
        Contrato contrato = new Contrato(archivo);
        SoftAssertions softly = new SoftAssertions();

        Stream.of("requestBodies", "responses")
                .flatMap(seccion -> contrato.raiz().path("components").path(seccion).properties().stream())
                .forEach(componente -> componente.getValue().path("content").forEach(json -> {
                    String esquema = json.at("/schema/$ref").asString().substring(1);
                    softly.assertThat(json.path("examples").size()).as("%s: ejemplos", componente.getKey())
                            .isPositive();
                    json.path("examples").forEach(referencia -> {
                        JsonNode valor = contrato.resolver(referencia).path("value");
                        softly.assertThat(contrato.validar(esquema, valor))
                                .as("%s: %s", componente.getKey(), referencia).isEmpty();
                    });
                }));

        softly.assertAll();
    }

    @ParameterizedTest
    @MethodSource("contratos")
    void propiedadesYParametros_tienenDescripcionYEjemploValido(String archivo) {
        Contrato contrato = new Contrato(archivo);
        SoftAssertions softly = new SoftAssertions();

        contrato.raiz().at("/components/schemas").properties().forEach(esquema -> esquema.getValue()
                .path("properties").properties().forEach(propiedad -> {
                    String puntero = "/components/schemas/" + esquema.getKey() + "/properties/" + propiedad.getKey();
                    softly.assertThat(propiedad.getKey()).as(puntero).matches("[a-z][A-Za-z0-9]*");
                    comprobarDescripcionYEjemplo(softly, contrato, puntero, puntero);
                }));
        contrato.raiz().at("/components/parameters").propertyNames().forEach(parametro -> {
            String puntero = "/components/parameters/" + parametro;
            comprobarDescripcionYEjemplo(softly, contrato, puntero, puntero + "/schema");
        });

        softly.assertAll();
    }

    @ParameterizedTest
    @MethodSource("contratos")
    void operaciones_estanCompletasYUsanReferencias(String archivo) {
        Contrato contrato = new Contrato(archivo);
        SoftAssertions softly = new SoftAssertions();

        contrato.raiz().path("paths").properties().forEach(path -> {
            softly.assertThat(path.getKey()).matches("(/([a-z0-9-]+|\\{[a-zA-Z0-9]+}))+");
            path.getValue().properties().forEach(operacion -> {
                String nombre = operacion.getKey() + " " + path.getKey();
                JsonNode definicion = operacion.getValue();
                softly.assertThat(definicion.propertyNames()).as(nombre).contains(
                        "tags", "summary", "description", "operationId", "parameters", "responses");
                softly.assertThat(definicion.path("parameters").valueStream()
                        .map(parametro -> contrato.resolver(parametro).path("name").asString()))
                        .as("%s: headers", nombre).containsAll(HEADERS);
                Stream.of(definicion.path("parameters").valueStream(), definicion.path("responses").valueStream(),
                        definicion.path("requestBody").isMissingNode()
                                ? Stream.<JsonNode>empty()
                                : Stream.of(definicion.path("requestBody")))
                        .flatMap(nodos -> nodos)
                        .forEach(nodo -> softly.assertThat(nodo.propertyNames()).as(nombre).containsExactly("$ref"));
                softly.assertThat(definicion.path("responses").propertyNames()).as(nombre).contains("400", "500");
                definicion.path("responses").properties().forEach(respuesta -> {
                    JsonNode declarada = contrato.resolver(respuesta.getValue());
                    declarada.at("/content/application~1problem+json/examples").forEach(referencia -> {
                        JsonNode ejemplo = contrato.resolver(referencia).path("value");
                        softly.assertThat(ejemplo.path("status").asString()).as(nombre).isEqualTo(respuesta.getKey());
                        softly.assertThat(declarada.path("description").asString()).as(nombre)
                                .contains(ejemplo.path("code").asString());
                    });
                });
            });
        });
        HEADERS.forEach(header -> {
            JsonNode definicion = contrato.raiz().at("/components/parameters/" + header);
            softly.assertThat(definicion.path("required").asBoolean()).as(header).isTrue();
            softly.assertThat(definicion.at("/schema/minLength").asInt()).as(header).isEqualTo(1);
        });

        softly.assertAll();
    }

    @ParameterizedTest
    @MethodSource("contratos")
    void esquemas_generanNombresDeDtoSinSufijoDuplicado(String archivo) {
        JsonNode componentes = new Contrato(archivo).raiz().path("components");

        // El generador añade el sufijo Dto: si el esquema ya lo tuviera, la clase acabaría en DtoDto
        assertThat(componentes.path("schemas").propertyNames()).noneMatch(nombre -> nombre.endsWith("Dto"));
    }

    private static void comprobarDescripcionYEjemplo(SoftAssertions softly, Contrato contrato, String puntero,
            String esquema) {
        JsonNode nodo = contrato.raiz().at(puntero);
        softly.assertThat(nodo.path("description").asString("")).as("%s: descripción", puntero).isNotBlank();
        softly.assertThat(nodo.has("example")).as("%s: ejemplo", puntero).isTrue();
        softly.assertThat(contrato.validar(esquema, nodo.path("example"))).as("%s: ejemplo", puntero).isEmpty();
    }
}
