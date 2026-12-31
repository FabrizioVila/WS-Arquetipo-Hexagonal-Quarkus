# Reglas de desarrollo del arquetipo Quarkus

Aplica estas reglas al mantener el arquetipo y al desarrollar servicios a partir de él. El CRUD de `Persona`
ilustra el flujo completo. Al adoptar el arquetipo, ajusta la identidad del servicio en el POM, Quarkus,
Compose y la configuración de observabilidad. Actualiza el README y adapta los ejemplos al dominio del servicio.

## Git y publicación

- **Commits.** Usa [Conventional Commits 1.0.0](https://www.conventionalcommits.org/es/v1.0.0/).
  Escribe `tipo(ámbito): descripción` o `tipo: descripción`. Usa una descripción breve en español,
  en infinitivo, con minúscula inicial y sin punto final. Explica el motivo en el cuerpo cuando haga falta.
- **Tipos.** Usa estos tipos según el propósito del cambio.
  - `feat` para una capacidad nueva del servicio o del arquetipo.
  - `fix` para una corrección funcional, de contrato o de persistencia.
  - `refactor` para reorganizar código conservando su comportamiento.
  - `docs` para documentación.
  - `test` para cambios exclusivos en pruebas.
  - `build` para el POM, dependencias, el wrapper o el empaquetado.
  - `ci` para la automatización de integración y publicación.
  - `chore` para mantenimiento de herramientas y configuración del repositorio.
- **Ámbito.** Usa un área reconocible, como `persona`, `openapi`, `flyway` u `observabilidad`. Por ejemplo,
  `feat(persona): agregar filtro por estado`.
- **Un commit, un propósito.** Incluye juntos el contrato, el código, las pruebas y la documentación
  que forman parte del mismo cambio. Separa el mantenimiento ajeno a ese objetivo.
- **Ramas.** Crea `<tipo>/<área>-<detalle>` desde `main` actualizado, por ejemplo `fix/persona-validar-version`.
  Integra los cambios en `main` exclusivamente mediante PR.
- **Pull requests.** Aplica el formato de los commits al título. Describe el propósito, el impacto en
  consumidores, datos o configuración y el resultado de las verificaciones. Enlaza la incidencia si existe.
- **Cambios incompatibles.** Añade `!` antes de los dos puntos y un pie `BREAKING CHANGE: <impacto y migración>`.
  Si afecta a un contrato publicado, incrementa también la versión mayor de su `info.version`.
- **Etiquetas de versión.** Publica un tag anotado `vX.Y.Z` en el commit integrado en `main`. Usa mayor para
  incompatibilidades públicas, menor para funcionalidades compatibles y parche para correcciones compatibles.
  La versión del repositorio y el `info.version` de cada contrato tienen ciclos propios. Conserva los tags publicados.
- **Agentes.** Haz commits, push y apertura de PR únicamente a petición del usuario. Pide autorización explícita
  antes de reescribir historia publicada con `rebase` o `amend`, usar `push --force` u omitir hooks con
  `--no-verify`.

## Desarrollo OpenAPI First

El contrato YAML en `src/main/resources/openapi/` es la fuente de verdad de la interfaz HTTP.

- Edita primero el contrato si cambian rutas, parámetros, cuerpos, esquemas o respuestas. Valídalo antes de
  implementar y registra cada contrato nuevo en el generador del `pom.xml`.
- Conserva los `operationId`, convenciones de ruta, códigos de estado y formatos públicos existentes.
  Revisa también los clientes generados al evaluar la compatibilidad de un cambio.
- Describe qué obtiene el consumidor y las condiciones relevantes para usar la operación. Omite SQL,
  tablas y detalles internos. Limita las rutas y campos al alcance del requerimiento.
- Usa `$ref` para reutilizar las respuestas genéricas `400` y `500` en `components/responses`.
  Conserva sus esquemas y ejemplos compartidos. Mantén las definiciones comunes coherentes entre contratos.
- Implementa en `resource` las interfaces generadas en `resource.api`. Corrige el contrato o el generador
  si necesitas cambiar los DTO de `dto` o las interfaces bajo `target/generated-sources/openapi/java`.
- Antes de aplicar un cambio incompatible, identifica los consumidores afectados, documenta la migración
  y confirma el cambio con el responsable del contrato. Considera incompatible quitar o renombrar un campo,
  volverlo obligatorio, restringir valores admitidos o cambiar una respuesta que usa el consumidor.
- Actualiza los ejemplos del YAML y las pruebas de contrato y HTTP en el mismo PR.

## Arquitectura y código

El paquete base del ejemplo es `com.empresa.mvcbase`. Organiza el código escrito a mano bajo
`src/main/java` con esta estructura.

```text
com.empresa.mvcbase
├── config       Configuración de la aplicación y de la plataforma
├── resource     Recursos REST que implementan las interfaces HTTP generadas
├── exception    Excepciones, códigos de error y mapeo a respuestas HTTP
├── mapper       Conversiones MapStruct entre DTO HTTP, modelos del servicio y entidades JPA
├── model        Comandos, consultas, resultados y otros tipos del negocio
├── entity       Entidades JPA que representan datos persistidos
├── repository   Repositorios Panache, consultas nativas y proyecciones de persistencia
├── service      Casos de uso, validaciones y transacciones
└── util         Utilidades compartidas, como el escape de patrones SQL
```

Maven genera los paquetes del contrato HTTP bajo `target/generated-sources/openapi/java`.

```text
com.empresa.mvcbase
├── dto          DTO HTTP de entrada y salida
└── resource
    └── api      Interfaces REST del contrato OpenAPI
```

Conserva la dirección `resource → service → repository`.

- `resource` adapta la solicitud y la respuesta HTTP. Usa los mapeadores MapStruct de `mapper` para convertir
  entre DTO HTTP y modelos del servicio. Mantén las entidades y las consultas de persistencia fuera del recurso.
- `service` concentra reglas de negocio, validaciones que también aplican a llamadas directas y límites
  transaccionales. Usa clases CDI concretas por defecto, con inyección por constructor. Define una interfaz
  cuando el contrato deba admitir implementaciones intercambiables. Mantén los tipos HTTP fuera de sus firmas.
- En `repository`, usa `PanacheRepository<Entidad>` para IDs `Long` y
  `PanacheRepositoryBase<Entidad, TipoId>` para otros tipos de ID. Usa `getEntityManager()` para las
  consultas nativas que requieran acceso directo a JPA y mantenlas en el repositorio correspondiente.
- Abre las transacciones en `service` y agrupa en una misma transacción las operaciones que deban ser atómicas.
- Usa los códigos y mapeadores de `exception` para representar errores públicos de manera consistente.
  Mantén los detalles de persistencia y las excepciones internas fuera de las respuestas.
- Respeta `.editorconfig`. Usa UTF-8, LF, cuatro espacios en Java, dos en YAML y JSON y hasta 120 columnas.
  Para Java, aplica el formato con Spotless. Maven comprueba el formato y la longitud de línea en `verify`.
  Gestiona las versiones de las extensiones Quarkus mediante el BOM del proyecto.

## Tipos del servicio

Aplica estas convenciones al crear un servicio con el arquetipo o añadir operaciones a un servicio existente.
Usa verbos del negocio en español para los métodos, comandos y consultas.

| Tipo | Patrón | Ejemplo |
|---|---|---|
| Entrada de escritura | `<Verbo><Entidad>Command` | `RegistrarPersonaCommand`, `ActualizarPersonaCommand` |
| Entrada de consulta | `<Verbo><Objeto>Query` | `ListarPersonasQuery`, `BuscarPersonaPorDocumentoQuery` |
| Salida del servicio | `<Entidad>Dto` o `<Entidad><Vista>Dto` | `PersonaDto`, `PersonaResumenDto` |
| Proyección nativa | `<Entidad><Vista>Projection` | `PersonaResumenProjection` |

- Agrupa los datos de una escritura en un comando. En actualizaciones con control de concurrencia, incluye
  la versión que leyó el cliente. Pasa el identificador de la ruta como argumento separado, una sola vez.
- Usa un objeto de consulta si hay más de dos filtros o si combinas filtros con paginación. Usa el plural
  si la operación devuelve una colección. Para obtener o eliminar por identificador, usa un argumento simple.
- Usa el nombre corto para el resultado habitual del servicio y añade la vista cuando cambie su contenido.
- Usa una proyección cuando el repositorio mapee las columnas de una consulta SQL nativa.
- Usa `record` para los tipos que solo transportan valores. Ubica los comandos, consultas y resultados en `model`,
  y las proyecciones SQL en `repository`. Usa los mapeadores para convertir los tipos HTTP generados y los del servicio.

## Persistencia y migraciones

- Crea migraciones Flyway nuevas en `src/main/resources/db/migration` con el formato
  `V<n>__descripcion.sql`. Conserva el contenido y el orden de las migraciones ya aplicadas.
- Mantén Hibernate en modo de validación de esquema y guarda los datos de ejemplo en `db/dev`.
- Verifica las migraciones en MariaDB tanto sobre una base vacía como sobre el esquema anterior cuando
  haya datos que conservar. Para cambios destructivos, acuerda el plan de migración antes de ejecutarlos.
- Usa consultas parametrizadas. Respalda las invariantes que deban sobrevivir a escrituras concurrentes
  con restricciones de base de datos y conserva el control de versión en las actualizaciones que lo requieran.
- Cuando agregues paginación, usa un orden estable y aplica los mismos filtros a la consulta y al conteo.

## Configuración y observabilidad

- Usa perfiles de Quarkus para separar desarrollo, pruebas y producción. Documenta las variables locales en
  `.env.example`. Lee las credenciales desde la configuración del entorno y mantenlas fuera de Git.
- Mantén credenciales y datos personales fuera de logs, trazas y etiquetas de métricas. Evita datos personales
  en rutas y parámetros de consulta nuevos. Conserva y verifica el enmascaramiento de los filtros existentes.
- Mantén disponibles los endpoints de salud y métricas definidos por la plataforma. Si cambia la identidad del
  servicio o el puerto, revisa el destino de Prometheus y los filtros del dashboard de Grafana.
- Usa `../infra-dev` para los servicios de desarrollo compartidos y Dev Services para la base de las pruebas.
  Sigue el [README](README.md) para preparar y ejecutar cada entorno.

## Pruebas y criterios de integración

- Usa JDK 25 y el Maven Wrapper desde la raíz. Ejecuta `.\mvnw.cmd` en PowerShell y `./mvnw` en Bash.
- Al modificar Java, aplica el perfil compartido con `.\mvnw.cmd spotless:apply` y comprueba el resultado
  con `.\mvnw.cmd spotless:check checkstyle:check`. Corrige las líneas de más de 120 columnas que queden
  tras el formateo. Ambos controles se ejecutan en la fase `verify` sobre producción y pruebas.
- Usa JUnit y Mockito para reglas de negocio. Usa `@QuarkusTest`, REST Assured y MariaDB con Dev Services
  para verificar HTTP y persistencia. Nombra las clases con sufijo `Test` y los métodos en español,
  como `obtener_personaInexistente_devuelve404`.
- Mantén `ArquitecturaTest` y `ContratoOpenApiTest` como comprobaciones de capas y contratos. Para un cambio
  funcional, cubre el caso principal y los errores o regresiones que correspondan al cambio.
- Antes de integrar cambios de código, API, migraciones o compilación, ejecuta `clean verify` con el wrapper
  y Docker disponible. JaCoCo exige cobertura mínima del 80 % de líneas por paquete de servicio.
  Consulta el informe en `target/site/jacoco`.
- Para cambios únicamente documentales, valida el formato, los enlaces y las rutas. Registra en el PR
  qué verificaste y cualquier comprobación pendiente.
