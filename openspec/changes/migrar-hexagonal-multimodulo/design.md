# Diseño: migración a hexagonal multimódulo

## Context

Motivación y alcance en [proposal.md](proposal.md). Condicionan el diseño estos hechos del código actual y de
Quarkus 4.0.2.1:

- `PersonaService` modifica una `PersonaEntity` gestionada y hace `flush`.
- `PersistenceExceptionMapper` reconoce excepciones de Hibernate y construye la respuesta HTTP.
- Quarkus lista `additional-docs-directory` con `URL.openStream()`. Para un directorio dentro de un JAR, el JDK
  devuelve una lista vacía sin error.
- `quarkus:dev` usa como directorio de trabajo el del módulo de la aplicación y busca ahí el `.env`.
- Quarkus avisa si un mismo paquete aparece en varios módulos indexados.

## Goals / Non-Goals

**Goals:** que cada límite entre capas se refleje en las dependencias Maven y que el código que funciona se mueva
con los mínimos cambios.

**Non-Goals:** probar cada adaptador con Quarkus de forma aislada o generalizar los puertos para otros recursos.

## Decisions

### 1. Módulos y paquetes

```text
boot --> adapter-in-rest -----> application --> domain
   \---> adapter-out-mariadb -----^
```

| Módulo | Paquetes bajo `com.empresa.mvcbase` | Clases |
|---|---|---|
| `domain` | `domain.model`, `domain.exception` | `Persona`, `TipoDocumento`, `CodigoError`, `DetalleError`, `NegocioException` |
| `application` | `application.port.in`, `application.port.out`, `application.model`, `application.exception`, `application.service` | `PersonaUseCase`, `PersonaRepositoryPort`, comandos, consulta, `PersonaDto`, `Pagina`, `ErrorPersistenciaException`, `PersonaService` |
| `adapter-in-rest` | `adapter.in.rest` y sus subpaquetes `api`, `dto`, `mapper`, `exception`, `config`, `util` | `PersonaResource`, `PersonaDtoMapper`, mapeadores de errores, `CodigoErrorHttp`, `JacksonConfig`, `ContextoLogFilter`, `FechaUtil` |
| `adapter-out-mariadb` | `adapter.out.mariadb` y sus subpaquetes `entity`, `repository`, `mapper`, `util` | `PersonaPersistenceAdapter`, `PersonaEntity`, `PersonaRepository`, `PersonaEntityMapper`, `SqlUtil` |
| `boot` | `boot.config` | `DatosPersonalesSpanProcessor` |

- Los subpaquetes por módulo evitan paquetes repartidos. El paquete base no cambia.
- Los artefactos se llaman `mvc-persona-service-<módulo>`. El padre conserva `mvc-persona-service`.
- `ContextoLogFilter` va en REST porque lee cabeceras con la API JAX-RS.
- `application`, `adapter-in-rest` y `adapter-out-mariadb` generan un índice Jandex, con la versión alineada con la
  del BOM. `domain` no tiene beans ni entidades.

### 2. Modelo y puertos

- `Persona` es un `record` de dominio con `@Builder(toBuilder = true)` de Lombok. Incluye `activo`, para que el
  servicio siga decidiendo que eliminar significa desactivar.
- `PersonaDto` sigue siendo el resultado del servicio. Se crea desde `Persona` con un método estático, porque
  `application` no admite MapStruct.
- `PersonaUseCase` tiene las cinco operaciones públicas actuales de `PersonaService`.

```java
public interface PersonaRepositoryPort {
    Persona registrar(Persona persona);
    Persona actualizar(Persona persona);
    Optional<Persona> buscarActivaPorId(Long idPersona);
    Optional<Persona> buscarPorDocumento(TipoDocumento codigoTipoDocumento, String numeroDocumento);
    List<Persona> buscarActivas(ListarPersonasQuery filtro);
    long contarActivas(ListarPersonasQuery filtro);
}
```

`PersonaPersistenceAdapter` implementa el puerto y delega en `PersonaRepository`, que conserva sus consultas, SQL y
pruebas. Alternativa descartada: pasar comandos y `PersonaDto` al adaptador. Exige menos cambios, pero repite el
defecto señalado en el proyecto de referencia.

### 3. Transacción y control de versión

`@Transactional`, las validaciones y la comparación con la versión del cliente siguen en `PersonaService`, en el
mismo orden. `actualizar` del adaptador recupera la entidad con `findById`, copia los datos y hace `flush`. Dentro de
la transacción del servicio, `findById` devuelve la entidad ya cargada, sin otra consulta, y Hibernate compara la
versión leída al principio. El mapeador ignora `version`, el identificador y las fechas.

El puerto documenta que las escrituras necesitan la transacción del servicio. Sin ella, `findById` leería una versión
nueva. Alternativa descartada: `merge` de una entidad separada, que cambia el mecanismo actual.

### 4. Errores

| Catálogo | Códigos |
|---|---|
| `CodigoError` (`domain`) | `VALIDACION` 400001, `NO_ENCONTRADO` 404001, `DUPLICADO` 409001, `CONFLICTO_VERSION` 409002 |
| `CodigoErrorHttp` (`adapter-in-rest`) | `CUERPO_INVALIDO` 400002, `PETICION_INVALIDA` 400003, `METODO_NO_PERMITIDO` 405001, `FORMATO_NO_ACEPTABLE` 406001, `FORMATO_NO_SOPORTADO` 415001, `ERROR_INTERNO` 500001 |

- Se conservan números, títulos y mensajes. `ErrorResponseFactory` acepta ambos catálogos mediante sobrecargas y
  calcula el estado HTTP. `WebApplicationExceptionMapper` devuelve la respuesta directamente, con las mismas reglas.
- Todas las operaciones del adaptador traducen `PersistenceException`, recorriendo las causas como hoy. Una
  restricción única produce `DUPLICADO`. `OptimisticLockException` y `SnapshotIsolationException` producen
  `CONFLICTO_VERSION`.
- Cualquier otro fallo produce `ErrorPersistenciaException`, de `application`, con la excepción original como causa.
  Su mapeador REST registra una vez "Error no controlado de persistencia" con esa causa y responde `500001`.
- Alternativa descartada: un único catálogo en `domain`, que mantendría en él códigos propios de HTTP.

### 5. Contratos OpenAPI

Los YAML pasan a `adapter-in-rest/src/main/contratos/openapi`, fuera de `resources`, y el generador los lee de ahí.
`boot` declara `contratos` como recurso Maven. Así hay una sola fuente y una sola copia en el classpath, siempre en las
clases de la aplicación. La carpeta `openapi` va en el origen porque `quarkus:dev` ignora `targetPath` al recargar.

Alternativas descartadas:

- Dejarlos en el JAR de REST: Quarkus no los encontraría en el paquete final.
- Tenerlos en ambos sitios: Quarkus cargaría y uniría cada contrato dos veces.
- Usar `META-INF/openapi.yaml`: no permite un archivo por recurso.

Flyway sí explora directorios dentro de los JAR, por lo que `db/migration` y `db/dev` van en `adapter-out-mariadb`.
El dashboard va en `boot`. Ninguna extensión lo lee: se copia a mano a `infra-dev`.

### 6. Compilación

- El padre centraliza versiones y configuración en `dependencyManagement` y `pluginManagement`, sin una sección
  `dependencies` propia.
- Las rutas a `config/format` usan `${maven.multiModuleProjectDirectory}`.
- MapStruct se configura en los dos adaptadores, y su procesador, solo en `annotationProcessorPaths`. `boot` repite esa
  configuración y declara Lombok, porque `quarkus:dev` recompila con ellas los cambios de todos los módulos.
- La regla del 80 % se declara en `application`, donde la cumplen las pruebas unitarias. `boot` genera el informe
  conjunto con `report-aggregate`. Una regla de JaCoCo que no encuentra paquetes pasa sin avisar, así que hay que
  comprobar que evalúa `application.service`.
- `boot` declara también `domain` y `application`, porque el informe conjunto solo recorre dependencias directas.
- `boot` configura `workingDir` en la raíz para que dev siga leyendo el `.env` actual. El comando pasa a ser
  `mvnw test-compile quarkus:dev`: con `compile`, Maven no puede resolver los `test-jar` de los módulos.

### 7. Pruebas

| Módulo | Pruebas |
|---|---|
| `domain` | `TipoDocumentoTest` |
| `application` | `PersonaServiceTest`, `PaginaTest` |
| `adapter-in-rest` | `PersonaDtoMapperTest` |
| `adapter-out-mariadb` | `PersonaEntityMapperTest`, `SqlUtilTest` |
| `boot` | Todos los `@QuarkusTest`, `DatosPersonalesSpanProcessorTest`, `ContratoOpenApiTest`, `ArquitecturaTest` |

- Los `@QuarkusTest` necesitan el servicio, los dos adaptadores y `MeterRegistry`. Solo `boot` los reúne con la
  configuración real.
- `PersonaDatos` queda en `application` con comandos y modelos. `PersonaEntityDatos`, en `adapter-out-mariadb`, crea
  las entidades. Ambas se comparten con un `test-jar` que incluye solo esas clases.
- `Contrato` y `ContratoFilter` van en `boot`, único módulo con los YAML en el classpath. `archivos()` los lista desde
  el classpath, sin una ruta relativa.
- `bloqueoOptimista_devuelve409` provoca la excepción desde el `PersonaRepository` espiado, porque la traducción
  ocurre ahora en el adaptador. Comprueba el mismo resultado.
- `ArquitecturaTest` excluye los `-tests.jar`, que `DoNotIncludeTests` no filtra.

### 8. Reglas de `AGENTS.md` que cambian

| Regla actual | Cambio | Justificación |
|---|---|---|
| Contratos en `src/main/resources/openapi/` | `adapter-in-rest/src/main/contratos/openapi/` | Quarkus no lista directorios dentro de un JAR |
| Árbol de paquetes único | Árbol por módulo | Evita paquetes repartidos y refleja los límites |
| Dirección `resource → service → repository` | Adaptadores → `application` → `domain` | Invierte la dependencia de la persistencia |
| Clases CDI concretas por defecto | Puertos de entrada y salida como interfaces | Son el límite entre módulos |
| Comandos, consultas y resultados en `model` | `application.model`; el modelo, en `domain.model` | El dominio no conoce los casos de uso |
| Errores en `exception` | Catálogo y traducción por capa | Separa negocio, persistencia y HTTP |
| Migraciones en `src/main/resources/db` | `adapter-out-mariadb/src/main/resources/db` | Pertenecen al motor |
| Rutas de JaCoCo y del código generado | Rutas del módulo correspondiente | Cada módulo tiene su `target` |

Las demás reglas se conservan.

## Risks / Trade-offs

- [El paquete final publica un contrato vacío aunque pasen las pruebas] → Comparar `/q/openapi` del paquete final con
  el de referencia.
- [La comprobación optimista deja de actuar] → Conservar la prueba de actualizaciones simultáneas y no usar `merge`.
- [Quarkus no detecta beans de un módulo] → Índice Jandex y arranque completo en las pruebas de `boot`.
- [Se pierde alguna prueba al moverla] → Comparar los casos ejecutados con los de referencia.
- [Dos catálogos podrían repetir un código] → Documentar en `AGENTS.md` qué catálogo corresponde a cada error.
- [Las pruebas con Quarkus se concentran en `boot`] → Se acepta a cambio de probar la configuración real.

## Migration Plan

Todo se integra en un solo PR desde `refactor/arquitectura-hexagonal-multimodulo`. No cambian los datos ni las
migraciones, así que para volver atrás basta con revertir el PR y desplegar la versión anterior.
