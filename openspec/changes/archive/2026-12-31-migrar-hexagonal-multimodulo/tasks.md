# Tareas

Durante los grupos 2 a 5 el proyecto puede no compilar entero. Cada tarea indica qué módulos deben hacerlo.

## 1. Referencia

- [x] 1.1 Crear la rama `refactor/arquitectura-hexagonal-multimodulo` y ejecutar `clean verify` antes de cambiar nada.
  Verificar que pasa y guardar fuera del repositorio la lista de casos de prueba y la cobertura
- [x] 1.2 Arrancar la aplicación empaquetada y guardar `/q/openapi`, los nombres de métricas y una respuesta de cada
  error reproducible. Verificar que el contrato guardado contiene las rutas de Persona

## 2. Padre, dominio y aplicación

- [x] 2.1 Convertir el POM raíz en padre con `dependencyManagement` y `pluginManagement`, y crear los POM de los
  módulos. Verificar con `mvnw validate` y que el padre no impone dependencias
- [x] 2.2 Mover a `domain` `TipoDocumento`, `DetalleError`, `NegocioException` y los cuatro códigos de negocio, y
  crear `Persona`. Verificar con `TipoDocumentoTest` y que `domain` no tiene dependencias de ejecución
- [x] 2.3 Mover a `application` los comandos, la consulta, `Pagina` y `PersonaDto`, y crear los puertos y
  `ErrorPersistenciaException`. Verificar que `PaginaTest` pasa
- [x] 2.4 Adaptar `PersonaService` a los puertos sin cambiar el orden de validaciones, logs, métricas ni
  transacciones. Verificar que pasan todos los casos de `PersonaServiceTest`
- [x] 2.5 Reubicar `PersonaDatos` y publicarlo en un `test-jar`. Verificar que contiene solo los datos de prueba
- [x] 2.6 Aplicar la regla de JaCoCo en `application`. Verificar que evalúa `application.service` subiendo
  temporalmente el mínimo hasta que falle

## 3. Adaptador MariaDB

- [x] 3.1 Mover la entidad, `PersonaRepository`, `SqlUtil`, `db/migration` y `db/dev` sin cambiar el SQL. Verificar
  que `SqlUtilTest` pasa y que Git reconoce las migraciones como movidas sin cambios
- [x] 3.2 Adaptar `PersonaEntityMapper` a `Persona` y crear `PersonaEntityDatos`. Verificar que pasan todos los casos
  de `PersonaEntityMapperTest`
- [x] 3.3 Crear `PersonaPersistenceAdapter` con la traducción de errores del diseño. Verificar que el módulo compila
  sin dependencias HTTP y genera el índice Jandex

## 4. Adaptador REST

- [x] 4.1 Mover los contratos a `src/main/contratos/openapi`, junto con la plantilla y la configuración del generador. Verificar
  que genera las mismas interfaces y DTO, salvo el paquete
- [x] 4.2 Mover `PersonaResource`, `PersonaDtoMapper`, `FechaUtil`, `JacksonConfig` y `ContextoLogFilter`. Verificar
  que pasan todos los casos de `PersonaDtoMapperTest`
- [x] 4.3 Crear `CodigoErrorHttp`, adaptar `ErrorResponseFactory` y los mapeadores, y sustituir
  `PersistenceExceptionMapper` por el de `ErrorPersistenciaException`. Verificar que el módulo compila sin JPA y que
  los códigos, títulos y mensajes coinciden con los anteriores

## 5. Arranque e integración

- [x] 5.1 Mover a `boot` `application.properties`, el dashboard y `DatosPersonalesSpanProcessor`, y declarar los
  contratos como recurso. Verificar que `boot/target/classes/openapi/persona.yaml` existe
- [x] 5.2 Mover los `@QuarkusTest`, `Contrato`, `ContratoFilter` y `ContratoOpenApiTest`, y adaptar
  `bloqueoOptimista_devuelve409`. Verificar que pasan con MariaDB, incluidas las escrituras simultáneas
- [x] 5.3 Actualizar `ArquitecturaTest` con las reglas hexagonales y conservar las actuales que sigan aplicando.
  Verificar que pasa y que falla al introducir temporalmente una dependencia prohibida
- [x] 5.4 Configurar el informe conjunto de JaCoCo. Verificar que incluye los cinco módulos
- [x] 5.5 Configurar `workingDir` y ajustar el comando de dev. Verificar que lee el `.env` de la raíz y recarga un
  cambio hecho en un adaptador y otro en el contrato

## 6. Contenedor y documentación

- [x] 6.1 Mover el Dockerfile a `boot` y actualizar Compose y `.dockerignore`. Verificar que la imagen se construye y
  el contenedor queda sano
- [x] 6.2 Actualizar `AGENTS.md` con los cambios justificados en el diseño. Verificar que las demás reglas no cambian
- [x] 6.3 Actualizar el README: módulos, comandos, rutas, ejemplo de Persona, pasos para añadir un recurso y uso de
  los dos catálogos. Verificar los enlaces y ejecutar los comandos documentados

## 7. Comprobación final

- [x] 7.1 Ejecutar `clean verify` desde la raíz. Verificar que pasa, sin avisos de paquetes repartidos, y que están
  todos los casos de prueba de la referencia
- [x] 7.2 Revisar `dependency:tree` por módulo. Verificar que cada uno cumple la tabla de dependencias permitidas y que
  Panache, MariaDB y Flyway se declaran solo en `adapter-out-mariadb`
- [x] 7.3 Arrancar la aplicación empaquetada y compararla con la referencia: `/q/openapi`, Swagger UI, salud, métricas,
  errores y migraciones. Verificar que no hay diferencias de comportamiento
- [x] 7.4 Comprobar en Grafana el dashboard, los logs y las trazas. Verificar que los datos personales siguen ocultos
