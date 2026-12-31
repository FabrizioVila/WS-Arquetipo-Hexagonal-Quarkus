# mvc-persona-service

Servicio base con Quarkus 4.0.2.1, Java 25 y MariaDB. El CRUD de `Persona` muestra el flujo API First, desde
el [contrato OpenAPI](src/main/resources/openapi/persona.yaml) hasta la persistencia y la observabilidad.

## Requisitos

- JDK 25, con `JAVA_HOME` apuntando a él.
- Docker para los servicios compartidos y las pruebas que usan MariaDB.
- Maven Wrapper desde la raíz del repositorio. Descarga Maven 3.9.16, la versión mínima exigida por el
  [POM](pom.xml). Usa `.\mvnw.cmd` en PowerShell y `./mvnw` en Bash.

Si Maven devuelve `PKIX path building failed` y el certificado de tu entorno está instalado en Windows,
puedes usar el almacén de certificados del sistema.

```powershell
$env:MAVEN_OPTS = "-Djavax.net.ssl.trustStoreType=Windows-ROOT -Djavax.net.ssl.trustStore=NUL"
```

## Preparar la infraestructura local

Configura el directorio hermano [`infra-dev`](../infra-dev/README.md) y levanta sus perfiles `mariadb` y `grafana`.
Desde la raíz de este repositorio, prepara el usuario y la base `mvcbase` la primera vez.

```powershell
..\infra-dev\scripts\nuevo-proyecto.ps1 -Nombre mvcbase -Motor mariadb
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
```

Copia el valor de `DB_PASSWORD` de `../infra-dev/proyectos/mvcbase.env` al `.env` de este repositorio.

## Ejecutar en dev

```powershell
.\mvnw.cmd quarkus:dev
```

El perfil `dev` conecta a MariaDB en `localhost:3307`. Flyway aplica las migraciones de `db/migration` y carga
los datos de ejemplo de `db/dev`. Los datos se conservan entre arranques. Para cambiar el puerto, añade por
ejemplo `"-Dquarkus.http.port=8091"` al comando.

| Qué | URL |
|---|---|
| API | <http://localhost:8090/api/v1/persona> |
| Contrato OpenAPI | <http://localhost:8090/q/openapi> |
| Swagger UI | <http://localhost:8090/q/swagger-ui> |
| Dev UI | <http://localhost:8090/q/dev-ui> |
| Salud | <http://localhost:8090/q/health> |
| Disponibilidad, incluida la base de datos | <http://localhost:8090/q/health/ready> |
| Métricas | <http://localhost:8090/q/metrics> |

## Ejecutar en contenedor

```powershell
.\mvnw.cmd package
docker compose --env-file .env -f infra/compose.yaml up -d --build --wait
```

El [Compose de la aplicación](infra/compose.yaml) usa la red externa `infra-dev` y el empaquetado JVM de
`target/quarkus-app`. Ejecuta el perfil `prod` con la configuración local del Compose y aplica las migraciones de
`db/migration`. Publica el puerto interno 8080 en `127.0.0.1:8090`. Si quieres ejecutarlo a la vez que
`quarkus:dev`, asigna otro `APP_PORT`.

Para detener la aplicación, ejecuta `docker compose --env-file .env -f infra/compose.yaml down`.

## Observabilidad local

En ambos modos, la aplicación envía trazas y logs por OTLP a Grafana LGTM y expone métricas
en `/q/metrics`. Prometheus está en <http://localhost:9090> y Grafana en <http://localhost:3000>.

Prometheus lee `../infra-dev/observabilidad/targets/mvc-persona-service.yaml`, que apunta a
`host.docker.internal:8090` con `job: mvc-persona-service`. Si cambias el puerto de la instancia que
quieres monitorizar, ajusta ese destino.

El dashboard [Persona](src/main/resources/META-INF/grafana/grafana-dashboard-persona.json) se copia a
`../infra-dev/observabilidad/dashboards/mvc-persona-service/`. El panel de Loki enlaza cada log con su traza
mediante `trace_id`. Al renombrar el servicio, alinea el nombre de aplicación, el `job` del destino y los filtros
`job` y `service_name` del dashboard.

## Configuración en producción

El perfil `prod` recibe la conexión de base de datos y el endpoint del Collector de la plataforma por variables
de entorno.

| Variable | Uso | Por defecto |
|---|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | URL JDBC y credenciales de MariaDB | Obligatorias |
| `OTLP_ENDPOINT` | Collector, por `http/protobuf` | `http://localhost:4318` |
| `TRACES_SAMPLER_RATIO` | Proporción de trazas que se guardan | `0.1` |

## Pruebas

```powershell
.\mvnw.cmd test
.\mvnw.cmd test "-Dtest=PersonaServiceTest"
.\mvnw.cmd clean verify
```

En el perfil `test`, Quarkus Dev Services levanta MariaDB 11.8.10 en Docker y se desactiva el SDK de
OpenTelemetry. La suite incluye pruebas unitarias, de repositorio, HTTP, de contrato y de arquitectura.
`clean verify` genera el informe combinado en `target/site/jacoco` y exige un 80 % de cobertura de líneas
por paquete de servicio.

## Formato Java

Desde la raíz, usa estos comandos en PowerShell. En Bash, sustituye `.\mvnw.cmd` por `./mvnw`.

```powershell
.\mvnw.cmd spotless:apply
.\mvnw.cmd spotless:check checkstyle:check
```

Spotless aplica el perfil compartido de Eclipse con cuatro espacios de sangría y un margen de 120 columnas.
Checkstyle exige el máximo de 120 columnas en los fuentes Java de producción y pruebas. Si el formateador deja
una línea larga, ajústala manualmente y repite la comprobación. Ambos controles se ejecutan en la fase
`verify` de Maven. Su alcance son `src/main/java` y `src/test/java`.

## Ejemplo de servicio Persona

Las firmas de `PersonaService` ilustran las [reglas para tipos del servicio](AGENTS.md#tipos-del-servicio).

```java
PersonaDto registrar(RegistrarPersonaCommand command);
PersonaDto actualizar(Long idPersona, ActualizarPersonaCommand command);
PersonaDto obtenerPorId(Long idPersona);
Pagina<PersonaDto> listar(ListarPersonasQuery query);
void eliminar(Long idPersona);
```

En `actualizar`, el identificador proviene de la ruta y se pasa una sola vez. Para obtener o eliminar
por identificador basta el parámetro simple.

En el registro, `PersonaResource` implementa la interfaz generada `resource.api.PersonaApi` y convierte
la petición en un comando con `PersonaDtoMapper`. El servicio valida el documento, la fecha mínima y
la unicidad. Usa `PersonaEntityMapper` y `PersonaRepository` para guardar la entidad y devolver el resultado.
Las escrituras delimitan la transacción con `@Transactional`. El servicio recibe las dependencias por
constructor, generado con `@RequiredArgsConstructor`.

En el listado, el recurso convierte los filtros y la paginación en `ListarPersonasQuery`. El repositorio
busca las entidades activas y cuenta las coincidencias con los mismos criterios dentro de una transacción del
servicio. El servicio devuelve `Pagina<PersonaDto>` y el recurso la convierte en `PersonaPaginadoResponseDto`.

## Añadir un recurso

1. Escribe `src/main/resources/openapi/<recurso>.yaml` a partir de `persona.yaml`. `ContratoOpenApiTest` comprueba
   las convenciones y los ejemplos. Los componentes comunes, como `ProblemDetail`, deben ser iguales en todos los
   contratos, porque Swagger UI los muestra unidos.
2. Añade en el `pom.xml` una `<execution>` del generador con ese contrato.
3. Crea la migración `V<n>__crear_tabla_<recurso>.sql` y la entidad.
4. Define las firmas según las [reglas para tipos del servicio](AGENTS.md#tipos-del-servicio) y adapta
   el ejemplo de Persona a las operaciones del recurso, con sus tests primero.
5. Si aporta al monitoreo del recurso, añade un dashboard en `META-INF/grafana`.
6. Ejecuta `.\mvnw.cmd clean verify` en PowerShell o `./mvnw clean verify` en Bash.

Los códigos de error nuevos van en `CodigoError`, y el dato personal nuevo, fuera de URL, logs y trazas.
Un cuerpo de más de 10 MB lo rechaza el servidor HTTP con un 413 sin cuerpo, antes de llegar a la API.

## Respuestas de error

La API devuelve los errores con cuerpo en `application/problem+json`, según RFC 9457. El `400` cubre entradas
inválidas y el `409` cubre conflictos con el estado actual, como un documento duplicado o una versión
desactualizada. La descripción de cada respuesta en OpenAPI enumera los códigos posibles.

Desde la versión `2.0.0` del contrato, los clientes leen el código estable de seis dígitos en `code`,
el estado HTTP en `status` y el mensaje en `detail`. El campo `type` identifica el problema mediante una URI
estable. Los detalles por campo están en `errors`, cuando corresponda. Las respuestas exitosas con cuerpo
usan `application/json`. El prefijo de las rutas sigue siendo `/api/v1`.
