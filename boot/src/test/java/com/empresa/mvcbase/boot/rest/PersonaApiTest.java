package com.empresa.mvcbase.boot.rest;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;

import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.logging.Handler;
import java.util.logging.Logger;
import java.util.stream.IntStream;

import org.jboss.logmanager.ExtHandler;
import org.jboss.logmanager.ExtLogRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.empresa.mvcbase.boot.contrato.Contrato;
import com.empresa.mvcbase.boot.contrato.ContratoFilter;
import com.empresa.mvcbase.adapter.out.mariadb.repository.PersonaRepository;

import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.mockito.InjectSpy;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@QuarkusTest
class PersonaApiTest {

    private static final Contrato CONTRATO = new Contrato("persona.yaml");
    private static final String PERSONAS = "/persona";
    private static final String PERSONA = "/persona/{idPersona}";
    private static final int PETICIONES_SIMULTANEAS = 8;

    @InjectSpy
    PersonaRepository personaRepository;

    @BeforeEach
    void vaciarTabla() {
        QuarkusTransaction.requiringNew().run(personaRepository::deleteAll);
    }

    // --- Registrar

    @Test
    void registrar_conDatosValidos_devuelve201YLaUbicacionDelRecurso() {
        // when
        Response creada = peticion().body(persona("45678912")).post(PERSONAS);

        // then
        creada.then().statusCode(201)
                .body("numeroDocumento", equalTo("45678912"))
                .body("version", equalTo(0));
        String ubicacion = creada.header("Location");
        assertThat(ubicacion).endsWith(CONTRATO.basePath() + "/persona/" + creada.jsonPath().getLong("idPersona"));
        Map<String, Object> consultada = conHeaders(given()).get(ubicacion).then().statusCode(200)
                .extract().jsonPath().getMap("");
        assertThat(consultada).isEqualTo(creada.jsonPath().getMap(""));
    }

    @Test
    void registrar_sinCamposOpcionales_losOmiteEnLaRespuesta() {
        // given
        Map<String, Object> persona = persona("45678912");
        List.of("segundoApellido", "correo", "telefono").forEach(persona::remove);

        // when / then
        peticion().body(persona).post(PERSONAS)
                .then().statusCode(201)
                .body("$", not(hasKey("segundoApellido")))
                .body("$", not(hasKey("correo")));
    }

    @Test
    void registrar_sinCamposObligatorios_devuelve400ConElDetalleDeCadaCampo() {
        peticion().body("{}").post(PERSONAS)
                .then().statusCode(400)
                .body("code", equalTo(400001))
                .body("type", equalTo("urn:empresa:problem:400001"))
                .body("errors.campo", hasItems(
                        "codigoTipoDocumento", "numeroDocumento", "nombres", "primerApellido", "fechaNacimiento"));
    }

    @ParameterizedTest
    @CsvSource({
            "nombres, '   '",
            "primerApellido, ''",
            "numeroDocumento, 1234-567",
            "numeroDocumento, 12345",
            "correo, no-es-un-correo",
            "correo, ''",
            "fechaNacimiento, 0000-01-01",
            "fechaNacimiento, 1899-12-31",
            "telefono, 98-76"
    })
    void registrar_conUnCampoInvalido_devuelve400ConEseCampo(String campo, String valor) {
        // given
        Map<String, Object> persona = persona("45678912");
        persona.put(campo, valor);

        // when / then
        peticion().body(persona).post(PERSONAS)
                .then().statusCode(400)
                .body("code", equalTo(400001))
                .body("errors.campo", hasItem(campo));
    }

    @Test
    void registrar_aceptaLaFechaMinima() {
        Map<String, Object> persona = persona("45678912");
        persona.put("fechaNacimiento", "1900-01-01");

        peticion().body(persona).post(PERSONAS).then().statusCode(201)
                .body("fechaNacimiento", equalTo("1900-01-01"));
    }

    @Test
    void registrar_conFechaDeNacimientoFutura_devuelve400() {
        Map<String, Object> persona = persona("45678912");
        persona.put("fechaNacimiento", LocalDate.now().plusDays(2).toString());

        peticion().body(persona).post(PERSONAS)
                .then().statusCode(400)
                .body("errors.campo", contains("fechaNacimiento"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"AB123456", "1234567"})
    void registrar_conDniQueNoTiene8Digitos_devuelve400(String numeroDocumento) {
        peticion().body(persona(numeroDocumento)).post(PERSONAS)
                .then().statusCode(400)
                .body("code", equalTo(400001))
                .body("errors.campo", contains("numeroDocumento"));
    }

    @Test
    void registrar_conPasaporteAlfanumerico_devuelve201() {
        Map<String, Object> persona = persona("XK204817");
        persona.put("codigoTipoDocumento", "PASAPORTE");

        peticion().body(persona).post(PERSONAS)
                .then().statusCode(201)
                .body("codigoTipoDocumento", equalTo("PASAPORTE"))
                .body("numeroDocumento", equalTo("XK204817"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"nombres\": ", "no es json", "[]", ""})
    void registrar_conCuerpoIlegible_devuelve400(String cuerpo) {
        peticion().body(cuerpo).post(PERSONAS)
                .then().statusCode(400)
                .body("detail", not(equalTo("")));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "codigoTipoDocumento | \"RUC\"",
            "fechaNacimiento     | \"14/05/1990\"",
            "fechaNacimiento     | \"1990-05-14T23:00:00Z\"",
            "fechaNacimiento     | 7000",
            "nombres             | 123",
            "numeroDocumento     | 45678912"
    })
    void registrar_conValorDeOtroTipoOFormato_devuelve400ConElCampo(String campo, String valorJson) {
        // given
        Map<String, Object> persona = persona("45678912");
        persona.put(campo, JsonMapper.shared().readTree(valorJson));

        // when / then
        peticion().body(JsonMapper.shared().writeValueAsString(persona)).post(PERSONAS)
                .then().statusCode(400)
                .body("code", equalTo(400002))
                .body("errors.campo", contains(campo));
    }

    @Test
    void registrar_sinLosHeadersObligatorios_devuelve400ConCadaHeader() {
        contrato().contentType(ContentType.JSON).body(persona("45678912")).post(PERSONAS)
                .then().statusCode(400)
                .body("errors.campo", contains("aplicacion", "idTransaccion", "ipUsuario", "negocio"));
    }

    @Test
    void registrar_conOtroContentType_devuelve415() {
        conHeaders(contrato()).contentType(ContentType.TEXT).body("hola").post(PERSONAS)
                .then().statusCode(415).body("code", equalTo(415001));
    }

    @Test
    void registrar_conDocumentoRepetido_devuelve409() {
        registrar("45678912");

        peticion().body(persona("45678912")).post(PERSONAS)
                .then().statusCode(409).body("code", equalTo(409001));
    }

    @Test
    void registrar_conDocumentoDeUnaPersonaEliminada_devuelve409() {
        // given
        peticion().delete(PERSONA, registrar("45678912")).then().statusCode(204);

        // when / then
        peticion().body(persona("45678912")).post(PERSONAS)
                .then().statusCode(409).body("code", equalTo(409001));
    }

    @Test
    void registrar_elMismoDocumentoALaVez_soloAceptaUnaPeticion() throws Exception {
        List<Integer> codigos = aLaVez(() -> codigo(peticion().body(persona("45678912")).post(PERSONAS)));

        assertThat(codigos).containsOnlyOnce(201).containsOnly(201, 409001);
    }

    @Test
    void registrar_conDocumentoRepetidoEnLaBaseDeDatos_noEscribeElDocumentoEnElLog() {
        // given: la comprobación previa no ve el duplicado, como en dos peticiones simultáneas
        registrar("45678912");
        doReturn(Optional.empty()).when(personaRepository).buscarPorDocumento(any(), any());
        List<String> mensajes = new CopyOnWriteArrayList<>();
        Handler captura = new ExtHandler() {
            @Override
            protected void doPublish(ExtLogRecord registro) {
                mensajes.add(registro.getFormattedMessage());
                for (Throwable e = registro.getThrown(); e != null; e = e.getCause()) {
                    mensajes.add(String.valueOf(e.getMessage()));
                }
            }
        };
        Logger raiz = Logger.getLogger("");
        raiz.addHandler(captura);
        raiz.info("control de captura");

        // when
        try {
            peticion().body(persona("45678912")).post(PERSONAS)
                    .then().statusCode(409).body("code", equalTo(409001));
        } finally {
            raiz.removeHandler(captura);
        }

        // then
        assertThat(mensajes).contains("control de captura");
        assertThat(mensajes).noneMatch(mensaje -> mensaje.contains("45678912"));
    }

    // --- Obtener

    @Test
    void obtener_personaInexistente_devuelve404() {
        peticion().get(PERSONA, 999_999)
                .then().statusCode(404)
                .body("code", equalTo(404001))
                .body("$", not(hasKey("errors")));
    }

    @ParameterizedTest
    @CsvSource({"abc, 400003", "0, 400001", "99999999999999999999, 400003"})
    void obtener_conIdentificadorInvalido_devuelve400(String idPersona, int codigo) {
        peticion().get(PERSONA, idPersona).then().statusCode(400).body("code", equalTo(codigo));
    }

    @Test
    void obtener_conAcceptNoDisponible_devuelve406() {
        peticion().accept(ContentType.XML).get(PERSONA, 1)
                .then().statusCode(406).body("code", equalTo(406001));
    }

    @Test
    void obtener_conAcceptSoloDeProblemDetails_devuelve406() {
        peticion().accept("application/problem+json").get(PERSONA, registrar("45678912"))
                .then().statusCode(406).body("code", equalTo(406001));
    }

    // --- Listar

    @Test
    void listar_devuelveSoloActivasConLaPaginacion() {
        // given
        registrar("10000001");
        registrar("10000002");
        registrar("10000003");
        peticion().delete(PERSONA, registrar("10000004")).then().statusCode(204);

        // when / then
        peticion().queryParam("page", 1).queryParam("size", 2).get(PERSONAS)
                .then().statusCode(200)
                .body("page", equalTo(1))
                .body("size", equalTo(2))
                .body("numberOfElements", equalTo(1))
                .body("totalPages", equalTo(2))
                .body("totalElements", equalTo(3))
                .body("data.numeroDocumento", contains("10000003"));
    }

    @Test
    void listar_filtraPorTipoDeDocumentoYTexto() {
        // given
        registrar("10000001");
        Map<String, Object> extranjera = persona("CE100002");
        extranjera.put("codigoTipoDocumento", "CE");
        peticion().body(extranjera).post(PERSONAS).then().statusCode(201);

        // when / then
        peticion().queryParam("codigoTipoDocumento", "CE").queryParam("texto", "maria").get(PERSONAS)
                .then().statusCode(200).body("data.numeroDocumento", contains("CE100002"));
        peticion().queryParam("texto", "inexistente").get(PERSONAS)
                .then().statusCode(200).body("data", empty()).body("totalPages", equalTo(0));
    }

    @ParameterizedTest
    @CsvSource({"size, 101", "size, 0", "page, -1", "page, abc", "codigoTipoDocumento, RUC"})
    void listar_conParametroInvalido_devuelve400(String parametro, String valor) {
        peticion().queryParam(parametro, valor).get(PERSONAS).then().statusCode(400);
    }

    // --- Actualizar

    @Test
    void actualizar_conLaVersionActual_guardaLosCambiosYSubeLaVersion() {
        // given
        long idPersona = registrar("45678912");
        Map<String, Object> cambios = persona("45678912");
        cambios.put("nombres", "María");
        cambios.remove("telefono");
        cambios.put("version", 0);

        // when
        Response actualizada = peticion().body(cambios).put(PERSONA, idPersona);

        // then
        actualizada.then().statusCode(200)
                .body("nombres", equalTo("María"))
                .body("version", equalTo(1))
                .body("$", not(hasKey("telefono")));
        Map<String, Object> consultada = peticion().get(PERSONA, idPersona).jsonPath().getMap("");
        assertThat(consultada).isEqualTo(actualizada.jsonPath().getMap(""));
    }

    @Test
    void actualizar_conVersionAntigua_devuelve409() {
        // given
        long idPersona = registrar("45678912");
        Map<String, Object> cambios = persona("45678912");
        cambios.put("version", 0);
        cambios.put("nombres", "Primera");
        peticion().body(cambios).put(PERSONA, idPersona).then().statusCode(200);

        // when / then
        cambios.put("nombres", "Segunda");
        peticion().body(cambios).put(PERSONA, idPersona)
                .then().statusCode(409).body("code", equalTo(409002));
    }

    @Test
    void actualizar_sinVersion_devuelve400() {
        peticion().body(persona("45678912")).put(PERSONA, 1)
                .then().statusCode(400).body("errors.campo", contains("version"));
    }

    @Test
    void actualizar_conDocumentoDeOtraPersona_devuelve409() {
        // given
        registrar("10000001");
        long idPersona = registrar("10000002");
        Map<String, Object> cambios = persona("10000001");
        cambios.put("version", 0);

        // when / then
        peticion().body(cambios).put(PERSONA, idPersona)
                .then().statusCode(409).body("code", equalTo(409001));
    }

    @Test
    void actualizar_personaInexistente_devuelve404() {
        Map<String, Object> cambios = persona("45678912");
        cambios.put("version", 0);

        peticion().body(cambios).put(PERSONA, 999_999).then().statusCode(404);
    }

    @Test
    void actualizar_laMismaVersionALaVez_soloAceptaUnaPeticion() throws Exception {
        // given
        long idPersona = registrar("45678912");

        // when
        List<Integer> codigos = aLaVez(() -> {
            Map<String, Object> cambios = persona("45678912");
            cambios.put("version", 0);
            cambios.put("nombres", Thread.currentThread().getName());
            return codigo(peticion().body(cambios).put(PERSONA, idPersona));
        });

        // then
        assertThat(codigos).containsOnlyOnce(200).containsOnly(200, 409002);
    }

    // --- Eliminar

    @Test
    void eliminar_personaActiva_devuelve204YDejaDeEstarDisponible() {
        // given
        long idPersona = registrar("45678912");

        // when / then
        peticion().accept(ContentType.JSON).delete(PERSONA, idPersona).then().statusCode(204);
        peticion().get(PERSONA, idPersona).then().statusCode(404);
        peticion().delete(PERSONA, idPersona).then().statusCode(404);
    }

    @ParameterizedTest
    @ValueSource(strings = {"1.9", "\"0\"", "true"})
    void actualizar_conVersionQueNoEsUnEntero_devuelve400(String version) {
        Map<String, Object> cambios = persona("45678912");
        cambios.put("version", JsonMapper.shared().readTree(version));

        peticion().body(JsonMapper.shared().writeValueAsString(cambios)).put(PERSONA, 1)
                .then().statusCode(400).body("errors.campo", contains("version"));
    }

    /** El servidor rechaza por Content-Length: basta enviar las cabeceras, sin transmitir los 10 MB. */
    @ParameterizedTest
    @CsvSource({"POST, /persona, /persona", "PUT, /persona/{idPersona}, /persona/1"})
    void cuerpoDeMasDe10Mb_devuelve413SinCuerpo(String metodo, String rutaContrato, String ruta) throws Exception {
        // given
        String cabeceras = String.join("\r\n",
                metodo + " " + CONTRATO.basePath() + ruta + " HTTP/1.1",
                "Host: localhost",
                "Content-Type: application/json",
                "Content-Length: " + (10 * 1024 * 1024 + 1),
                "Connection: close", "", "");

        // when
        String respuesta;
        try (Socket socket = new Socket("localhost", RestAssured.port)) {
            socket.setSoTimeout(10_000);
            socket.getOutputStream().write(cabeceras.getBytes(StandardCharsets.US_ASCII));
            respuesta = new String(socket.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        }

        // then
        assertThat(respuesta).startsWith("HTTP/1.1 413 ").endsWith("\r\n\r\n");
        JsonNode declarada = CONTRATO.respuesta(metodo, rutaContrato, 413);
        assertThat(declarada.isMissingNode()).isFalse();
        assertThat(declarada.has("content")).isFalse();
    }

    /** Código público del problema o estado HTTP de éxito. */
    private static int codigo(Response respuesta) {
        return respuesta.statusCode() < 400 ? respuesta.statusCode() : respuesta.jsonPath().getInt("code");
    }

    private long registrar(String numeroDocumento) {
        return peticion().body(persona(numeroDocumento)).post(PERSONAS)
                .then().statusCode(201).extract().jsonPath().getLong("idPersona");
    }

    private static RequestSpecification peticion() {
        return conHeaders(contrato()).contentType(ContentType.JSON);
    }

    private static RequestSpecification contrato() {
        return given().basePath(CONTRATO.basePath()).filter(new ContratoFilter(CONTRATO));
    }

    private static RequestSpecification conHeaders(RequestSpecification peticion) {
        return peticion.header("idTransaccion", "tx-1").header("aplicacion", "tests")
                .header("negocio", "pruebas").header("ipUsuario", "192.0.2.10");
    }

    private static Map<String, Object> persona(String numeroDocumento) {
        return new HashMap<>(Map.of(
                "codigoTipoDocumento", "DNI",
                "numeroDocumento", numeroDocumento,
                "nombres", "María Elena",
                "primerApellido", "Quispe",
                "segundoApellido", "Rojas",
                "fechaNacimiento", "1990-05-14",
                "correo", "maria.quispe@example.com",
                "telefono", "+51987654321"));
    }

    /** Lanza la misma petición desde varios hilos que arrancan juntos. */
    private static List<Integer> aLaVez(Callable<Integer> peticion) throws Exception {
        CyclicBarrier salida = new CyclicBarrier(PETICIONES_SIMULTANEAS);
        try (ExecutorService hilos = Executors.newFixedThreadPool(PETICIONES_SIMULTANEAS)) {
            List<Future<Integer>> respuestas = IntStream.range(0, PETICIONES_SIMULTANEAS)
                    .mapToObj(i -> hilos.submit(() -> {
                        salida.await();
                        return peticion.call();
                    }))
                    .toList();
            List<Integer> codigos = new ArrayList<>();
            for (Future<Integer> respuesta : respuestas) {
                codigos.add(respuesta.get());
            }
            return codigos;
        }
    }
}
