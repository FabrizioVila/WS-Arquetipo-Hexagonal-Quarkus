package com.empresa.mvcbase.boot.contrato;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import com.networknt.schema.Error;
import com.networknt.schema.SchemaLocation;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.dialect.Dialects;

import tools.jackson.databind.JsonNode;
import tools.jackson.dataformat.yaml.YAMLMapper;

/** Contrato OpenAPI del directorio {@code openapi} del classpath, para usarlo como referencia en los tests. */
public final class Contrato {

    private final String ruta;
    private final JsonNode raiz;
    private final SchemaRegistry esquemas = SchemaRegistry.withDialect(Dialects.getOpenApi31());

    public Contrato(String archivo) {
        this.ruta = "openapi/" + archivo;
        try (InputStream contenido = Contrato.class.getClassLoader().getResourceAsStream(ruta)) {
            this.raiz = new YAMLMapper().readTree(contenido);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Archivos de todos los contratos del proyecto. */
    public static List<String> archivos() {
        try (Stream<Path> archivos = Files.list(directorio())) {
            return archivos.map(archivo -> archivo.getFileName().toString()).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Path directorio() {
        try {
            return Path.of(Contrato.class.getClassLoader().getResource("openapi").toURI());
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    public JsonNode raiz() {
        return raiz;
    }

    public String basePath() {
        return URI.create(raiz.at("/servers/0/url").asString()).getPath();
    }

    /** Sigue el {@code $ref} si lo hay. */
    public JsonNode resolver(JsonNode nodo) {
        return nodo.has("$ref") ? raiz.at(nodo.get("$ref").asString().substring(1)) : nodo;
    }

    /** Respuesta declarada para la operación, o un nodo ausente si el contrato no la contempla. */
    public JsonNode respuesta(String metodo, String path, int status) {
        JsonNode respuesta = raiz.path("paths").path(path).path(metodo.toLowerCase()).path("responses")
                .path(String.valueOf(status));
        return resolver(respuesta);
    }

    /** Errores de un valor frente al esquema situado en el puntero JSON, por ejemplo {@code /components/schemas/X}. */
    public List<Error> validar(String puntero, JsonNode valor) {
        return esquemas.getSchema(SchemaLocation.of("classpath:" + ruta + "#" + puntero))
                .validate(valor, contexto -> contexto.executionConfig(
                        config -> config.formatAssertionsEnabled(true)));
    }
}
