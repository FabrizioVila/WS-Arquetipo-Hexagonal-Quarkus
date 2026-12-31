# mvc-persona-service

Servicio base con arquitectura hexagonal en módulos Maven, Quarkus 4.0.2.1, Java 25 y MariaDB. El CRUD de `Persona`
muestra el flujo API First, desde el
[contrato OpenAPI](adapter-in-rest/src/main/contratos/openapi/persona.yaml) hasta la persistencia y la
observabilidad.

## Estructura del repositorio

```text
boot --> adapter-in-rest -----> application --> domain
   \---> adapter-out-mariadb -----^
```

| Módulo | Contenido |
|---|---|
| `domain` | Modelo y errores de negocio, sin frameworks |
| `application` | Puertos, comandos, consultas, resultados y casos de uso |
| `adapter-in-rest` | Contratos OpenAPI, recursos REST y respuestas de error |
| `adapter-out-mariadb` | Entidades, consultas y migraciones |
| `boot` | Configuración, observabilidad, empaquetado y pruebas con Quarkus |

Las responsabilidades de cada paquete están en las [reglas de arquitectura](AGENTS.md#arquitectura-y-código).

El [POM de la raíz](pom.xml) es el padre de los módulos y centraliza versiones y plugins. El resto de la raíz contiene
lo que comparten.

| Ruta | Contenido |
|---|---|
| `AGENTS.md` | Reglas de desarrollo. `CLAUDE.md` las incluye |
| `.agents/skills` | Skills para agentes, con sus versiones en `skills-lock.json` |
| `config/format` | Perfil de formato de Eclipse y reglas de Checkstyle |
| `infra` | Compose de la aplicación |
| `openspec` | Planificación de cambios con OpenSpec. Los terminados están en `changes/archive` |

El motivo y las decisiones de la estructura actual están en el
[diseño de la migración](openspec/changes/archive/2026-12-31-migrar-hexagonal-multimodulo/design.md).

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
.\mvnw.cmd test-compile quarkus:dev
```

Ejecútalo desde la raíz. La fase `test-compile` prepara los módulos de los que depende `boot`. Los cambios en
cualquier módulo o contrato se recargan con la siguiente petición, y la clave se lee del `.env` de la raíz.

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
`boot/target/quarkus-app`. Ejecuta el perfil `prod` con la configuración local del Compose y aplica las migraciones de
`db/migration`. Publica el puerto interno 8080 en `127.0.0.1:8090`. Si quieres ejecutarlo a la vez que
`quarkus:dev`, asigna otro `APP_PORT`.

Para detener la aplicación, ejecuta `docker compose --env-file .env -f infra/compose.yaml down`.

## Observabilidad local

En ambos modos, la aplicación envía trazas y logs por OTLP a Grafana LGTM y expone métricas
en `/q/metrics`. Prometheus está en <http://localhost:9090> y Grafana en <http://localhost:3000>.

Prometheus lee `../infra-dev/observabilidad/targets/mvc-persona-service.yaml`, que apunta a
`host.docker.internal:8090` con `job: mvc-persona-service`. Si cambias el puerto de la instancia que
quieres monitorizar, ajusta ese destino.

El dashboard [Persona](boot/src/main/resources/META-INF/grafana/grafana-dashboard-persona.json) se copia a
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
.\mvnw.cmd test -pl application -am "-Dtest=PersonaServiceTest" "-Dsurefire.failIfNoSpecifiedTests=false"
.\mvnw.cmd clean verify
```

En el perfil `test`, Quarkus Dev Services levanta MariaDB 11.8.10 en Docker y se desactiva el SDK de
OpenTelemetry. Las pruebas unitarias están en el módulo que prueban. `boot` contiene las de repositorio, HTTP,
contrato y arquitectura, y la del filtro de datos personales en las trazas.

Para ejecutar una sola prueba, indica su módulo con `-pl`. La última opción evita el error de los módulos que no la
contienen.

`clean verify` genera el informe conjunto en `boot/target/site/jacoco-aggregate` y exige un 80 % de cobertura de
líneas por paquete de servicio.

## Formato Java

Desde la raíz, usa estos comandos en PowerShell. En Bash, sustituye `.\mvnw.cmd` por `./mvnw`.

```powershell
.\mvnw.cmd spotless:apply
.\mvnw.cmd spotless:check checkstyle:check
```

Spotless aplica el perfil compartido de Eclipse con cuatro espacios de sangría y un margen de 120 columnas.
Checkstyle exige el máximo de 120 columnas en los fuentes Java de producción y pruebas. Si el formateador deja
una línea larga, ajústala manualmente y repite la comprobación. Ambos controles se ejecutan en la fase
`verify` de Maven. Su alcance son `src/main/java` y `src/test/java` de cada módulo.

## Ejemplo de servicio Persona

Las firmas del puerto de entrada `PersonaUseCase` ilustran las
[reglas para tipos del servicio](AGENTS.md#tipos-del-servicio).

```java
PersonaDto registrar(RegistrarPersonaCommand command);
PersonaDto actualizar(Long idPersona, ActualizarPersonaCommand command);
PersonaDto obtenerPorId(Long idPersona);
Pagina<PersonaDto> listar(ListarPersonasQuery query);
void eliminar(Long idPersona);
```

En `actualizar`, el identificador proviene de la ruta y se pasa una sola vez. Para obtener o eliminar
por identificador basta el parámetro simple.

En el registro, `PersonaResource` implementa la interfaz generada `PersonaApi` y convierte la petición en un comando
con `PersonaDtoMapper`. `PersonaService` valida el documento, la fecha mínima y la unicidad, crea una `Persona` y la
guarda mediante el puerto de salida `PersonaRepositoryPort`. Las escrituras delimitan la transacción con
`@Transactional`. El servicio recibe las dependencias por constructor, generado con `@RequiredArgsConstructor`.

`PersonaPersistenceAdapter` implementa ese puerto con `PersonaRepository` y `PersonaEntityMapper`. También traduce los
errores de Hibernate, de modo que el servicio y REST no dependen de JPA.

En el listado, el recurso convierte los filtros y la paginación en `ListarPersonasQuery`. El repositorio
busca las entidades activas y cuenta las coincidencias con los mismos criterios dentro de una transacción del
servicio. El servicio devuelve `Pagina<PersonaDto>` y el recurso la convierte en `PersonaPaginadoResponseDto`.

## Añadir un recurso

1. Escribe `adapter-in-rest/src/main/contratos/openapi/<recurso>.yaml` a partir de `persona.yaml`.
   `ContratoOpenApiTest` comprueba las convenciones y los ejemplos. Los componentes comunes, como `ProblemDetail`,
   deben ser iguales en todos los contratos, porque Swagger UI los muestra unidos.
2. Añade en `adapter-in-rest/pom.xml` una `<execution>` del generador con ese contrato.
3. Crea en `domain` el modelo y sus reglas.
4. Define en `application` el puerto de entrada, según las
   [reglas para tipos del servicio](AGENTS.md#tipos-del-servicio), y el puerto de salida. Implementa el servicio, con
   sus tests primero.
5. Crea en `adapter-out-mariadb` la migración `V<n>__crear_tabla_<recurso>.sql`, la entidad, el repositorio y el
   adaptador que implementa el puerto de salida y traduce los errores de persistencia.
6. Implementa en `adapter-in-rest` el recurso y su mapeador a partir de la interfaz generada.
7. Añade en `boot` las pruebas HTTP y de repositorio y, si aporta al monitoreo del recurso, un dashboard en
   `META-INF/grafana`.
8. Ejecuta `.\mvnw.cmd clean verify` en PowerShell o `./mvnw clean verify` en Bash.

El dato personal nuevo se mantiene fuera de URL, logs y trazas.
Un cuerpo de más de 10 MB lo rechaza el servidor HTTP con un 413 sin cuerpo, antes de llegar a la API.

## Respuestas de error

Hay dos catálogos de códigos. Los errores de negocio nuevos van en `CodigoError`, de `domain`, y los propios de HTTP, en
`CodigoErrorHttp`, de `adapter-in-rest`. En ambos, los tres primeros dígitos son el estado de la respuesta, y un código
no puede repetirse.

La API devuelve los errores con cuerpo en `application/problem+json`, según RFC 9457. El `400` cubre entradas
inválidas y el `409` cubre conflictos con el estado actual, como un documento duplicado o una versión
desactualizada. La descripción de cada respuesta en OpenAPI enumera los códigos posibles.

Desde la versión `2.0.0` del contrato, los clientes leen el código estable de seis dígitos en `code`,
el estado HTTP en `status` y el mensaje en `detail`. El campo `type` identifica el problema mediante una URI
estable. Los detalles por campo están en `errors`, cuando corresponda. Las respuestas exitosas con cuerpo
usan `application/json`. El prefijo de las rutas sigue siendo `/api/v1`.
