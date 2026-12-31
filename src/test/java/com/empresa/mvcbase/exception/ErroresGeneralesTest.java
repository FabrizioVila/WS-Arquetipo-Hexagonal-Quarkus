package com.empresa.mvcbase.exception;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.specification.RequestSpecification;

@QuarkusTest
class ErroresGeneralesTest {

    @ConfigProperty(name = "quarkus.rest.path")
    String basePath;

    @Test
    void errorNoControlado_devuelve500SinDetallesInternos() {
        peticion().get("/errores-de-prueba/no-controlado")
                .then().statusCode(500)
                .contentType("application/problem+json")
                .body("status", equalTo(500))
                .body("code", equalTo(500001))
                .body("type", equalTo("urn:empresa:problem:500001"))
                .body(not(containsString("detalle interno")));
    }

    @Test
    void bloqueoOptimista_devuelve409() {
        peticion().get("/errores-de-prueba/bloqueo-optimista")
                .then().statusCode(409).body("code", equalTo(409002));
    }

    @Test
    void rutaInexistente_devuelve404ConElFormatoDeError() {
        peticion().get("/no-existe").then().statusCode(404).body("code", equalTo(404001));
    }

    @Test
    void metodoNoPermitido_devuelve405ConElFormatoDeError() {
        peticion().patch("/errores-de-prueba/no-controlado")
                .then().statusCode(405).body("code", equalTo(405001));
    }

    @Test
    void respuestaInvalida_devuelveErrorInterno() {
        peticion().get("/errores-de-prueba/respuesta-invalida")
                .then().statusCode(500).body("code", equalTo(500001));
    }

    private RequestSpecification peticion() {
        return given().basePath(basePath);
    }
}
