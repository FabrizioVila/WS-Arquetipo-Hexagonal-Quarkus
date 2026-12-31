package com.empresa.mvcbase.boot.rest;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.Test;

import com.empresa.mvcbase.adapter.out.mariadb.repository.PersonaRepository;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.mockito.InjectSpy;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.PersistenceException;

@QuarkusTest
class ErroresGeneralesTest {

    @ConfigProperty(name = "quarkus.rest.path")
    String basePath;

    @InjectSpy
    PersonaRepository personaRepository;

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
        doThrow(new OptimisticLockException("detalle interno")).when(personaRepository).buscarActivaPorId(any());

        obtenerPersona().then().statusCode(409).body("code", equalTo(409002));
    }

    @Test
    void falloDePersistencia_devuelve500SinDetallesInternos() {
        doThrow(new PersistenceException("detalle interno")).when(personaRepository).buscarActivaPorId(any());

        obtenerPersona().then().statusCode(500)
                .body("code", equalTo(500001))
                .body(not(containsString("detalle interno")));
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

    private Response obtenerPersona() {
        return peticion()
                .headers("idTransaccion", "1", "aplicacion", "pruebas", "negocio", "pruebas", "ipUsuario", "192.0.2.10")
                .get("/persona/1");
    }

    private RequestSpecification peticion() {
        return given().basePath(basePath);
    }
}
