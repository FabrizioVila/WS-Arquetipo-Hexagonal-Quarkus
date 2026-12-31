# Reglas de desarrollo del arquetipo Quarkus

Aplica estas reglas al mantener el arquetipo y al desarrollar servicios a partir de él. El CRUD de `Persona`
ilustra el flujo completo. Al adoptar el arquetipo, ajusta la identidad del servicio en los POM, Quarkus,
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
  - `build` para los POM, dependencias, el wrapper o el empaquetado.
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

El contrato YAML en `adapter-in-rest/src/main/contratos/openapi/` es la fuente de verdad de la interfaz HTTP.
`boot` lo incluye en las clases de la aplicación, porque Quarkus no lista directorios dentro de un JAR.

- Edita primero el contrato si cambian rutas, parámetros, cuerpos, esquemas o respuestas. Valídalo antes de
  implementar y registra cada contrato nuevo en el generador de `adapter-in-rest/pom.xml`.
- Conserva los `operationId`, convenciones de ruta, códigos de estado y formatos públicos existentes.
  Revisa también los clientes generados al evaluar la compatibilidad de un cambio.
- Describe qué obtiene el consumidor y las condiciones relevantes para usar la operación. Omite SQL,
  tablas y detalles internos. Limita las rutas y campos al alcance del requerimiento.
- Usa `$ref` para reutilizar las respuestas genéricas `400` y `500` en `components/responses`.
  Conserva sus esquemas y ejemplos compartidos. Mantén las definiciones comunes coherentes entre contratos.
- Implementa en `adapter.in.rest` las interfaces generadas en `adapter.in.rest.api`. Corrige el contrato o el
  generador si necesitas cambiar esas interfaces o los DTO de `adapter.in.rest.dto`.
- Antes de aplicar un cambio incompatible, identifica los consumidores afectados, documenta la migración
  y confirma el cambio con el responsable del contrato. Considera incompatible quitar o renombrar un campo,
  volverlo obligatorio, restringir valores admitidos o cambiar una respuesta que usa el consumidor.
- Actualiza los ejemplos del YAML y las pruebas de contrato y HTTP en el mismo PR.

## Arquitectura y código

El servicio sigue una arquitectura hexagonal en módulos Maven. Cada módulo declara solo las dependencias que
necesita, de modo que el compilador protege los límites entre capas.

```text
boot --> adapter-in-rest -----> application --> domain
   \---> adapter-out-mariadb -----^
```

El paquete base del ejemplo es `com.empresa.mvcbase`. Cada módulo usa su propio subpaquete, y ningún paquete se reparte
entre módulos.

```text
domain
├── domain.model                    Modelo y reglas del negocio
└── domain.exception                Excepción y códigos de los errores de negocio
application
├── application.port.in             Operaciones que ofrece la aplicación
├── application.port.out            Operaciones que necesita de la persistencia
├── application.model               Comandos, consultas y resultados
├── application.service             Casos de uso, validaciones y transacciones
└── application.exception           Fallos técnicos que declaran los puertos
adapter-in-rest
├── adapter.in.rest                 Recursos REST que implementan las interfaces HTTP generadas
├── adapter.in.rest.mapper          Conversiones MapStruct entre DTO HTTP y modelos de la aplicación
├── adapter.in.rest.exception       Códigos de error de HTTP y conversión de excepciones en respuestas
├── adapter.in.rest.config          Configuración de Jackson y contexto de los logs
└── adapter.in.rest.util            Utilidades del adaptador
adapter-out-mariadb
├── adapter.out.mariadb             Adaptadores que implementan los puertos de salida
├── adapter.out.mariadb.entity      Entidades JPA que representan datos persistidos
├── adapter.out.mariadb.repository  Repositorios Panache, consultas nativas y proyecciones de persistencia
├── adapter.out.mariadb.mapper      Conversiones MapStruct entre entidades y modelo de dominio
└── adapter.out.mariadb.util        Utilidades como el escape de patrones SQL
boot
└── boot.config                     Configuración de la plataforma
```

Maven genera los paquetes del contrato HTTP bajo `adapter-in-rest/target/generated-sources/openapi/java`.

```text
adapter-in-rest
├── adapter.in.rest.dto             DTO HTTP de entrada y salida
└── adapter.in.rest.api             Interfaces REST del contrato OpenAPI
```

Conserva la dirección de las dependencias: los adaptadores dependen de `application`, y `application`, de `domain`.
Un adaptador no conoce a otro. `ArquitecturaTest` comprueba estas reglas.

- `domain` contiene el modelo y sus reglas, sin frameworks. Solo admite Lombok, que no llega al ejecutable.
- `application` concentra reglas de negocio, validaciones que también aplican a llamadas directas y límites
  transaccionales. Define como interfaces los puertos de entrada y de salida, que son el límite entre módulos, con
  tipos de `application` y `domain` en sus firmas. Implementa los puertos de entrada en `service`, con clases CDI
  e inyección por constructor. Mantén los tipos HTTP y JPA fuera de este módulo.
- `adapter-in-rest` adapta la solicitud y la respuesta HTTP y usa los puertos de entrada. Usa los mapeadores MapStruct
  de `mapper` para convertir entre DTO HTTP y modelos de la aplicación.
- `adapter-out-mariadb` implementa los puertos de salida y convierte entre entidades y modelo de dominio. En
  `repository`, usa `PanacheRepository<Entidad>` para IDs `Long` y `PanacheRepositoryBase<Entidad, TipoId>` para
  otros tipos de ID. Usa `getEntityManager()` para las consultas nativas que requieran acceso directo a JPA y
  mantenlas en el repositorio correspondiente.
- `boot` une los módulos y contiene lo que solo existe al ejecutar: configuración, observabilidad y empaquetado.
- Abre las transacciones en `service` y agrupa en una misma transacción las operaciones que deban ser atómicas.
- Representa los errores públicos con el catálogo de su capa. Un error de negocio va en `CodigoError`, de `domain`, y
  uno propio de HTTP, en `CodigoErrorHttp`, de `adapter-in-rest`. No repitas un código entre ambos.
- Traduce las excepciones de persistencia en su adaptador: a `NegocioException` si corresponden a una regla de
  negocio y a `ErrorPersistenciaException` en cualquier otro caso. Conviértelas en respuestas HTTP con los mapeadores
  de `adapter.in.rest.exception`. Mantén los detalles de persistencia y las excepciones internas fuera de ellas.
- Respeta `.editorconfig`. Usa UTF-8, LF, cuatro espacios en Java, dos en YAML y JSON y hasta 120 columnas.
  Para Java, aplica el formato con Spotless. Maven comprueba el formato y la longitud de línea en `verify`.
  Gestiona las versiones de las extensiones Quarkus mediante el BOM del proyecto.

### Módulos Maven

- Declara las versiones y la configuración común en el POM de la raíz, y en cada módulo, solo las dependencias que usa.
  Las de persistencia van en `adapter-out-mariadb`.
- Genera el índice con `jandex-maven-plugin` en todo módulo con beans o entidades. Sin él, Quarkus no los encuentra.
- Configura MapStruct en los módulos con mapeadores. `boot` repite esa configuración y declara Lombok, porque
  `quarkus:dev` recompila con ellas los cambios de todos los módulos. Mantenlas iguales.
- Al añadir un módulo, decláralo también como dependencia directa de `boot`, para que entre en el informe de cobertura.

## Tipos del servicio

Aplica estas convenciones al crear un servicio con el arquetipo o añadir operaciones a un servicio existente.
Usa verbos del negocio en español para los métodos, comandos y consultas.

| Tipo | Patrón | Ejemplo |
|---|---|---|
| Modelo de dominio | `<Entidad>` | `Persona` |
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
- Usa `record` para los tipos que solo transportan valores. Ubica el modelo de dominio en `domain.model`, los comandos,
  consultas y resultados en `application.model`, y las proyecciones SQL en `adapter.out.mariadb.repository`. Usa los
  mapeadores para convertir los tipos HTTP generados y los del servicio.

## Persistencia y migraciones

- Crea migraciones Flyway nuevas en `adapter-out-mariadb/src/main/resources/db/migration` con el formato
  `V<n>__descripcion.sql`. Conserva el contenido y el orden de las migraciones ya aplicadas.
- Mantén Hibernate en modo de validación de esquema y guarda los datos de ejemplo en `db/dev`.
- Verifica las migraciones en MariaDB tanto sobre una base vacía como sobre el esquema anterior cuando
  haya datos que conservar. Para cambios destructivos, acuerda el plan de migración antes de ejecutarlos.
- Usa consultas parametrizadas. Respalda las invariantes que deban sobrevivir a escrituras concurrentes
  con restricciones de base de datos y conserva el control de versión en las actualizaciones que lo requieran.
- En una actualización, modifica la entidad ya leída en la transacción del servicio, sin `merge`, para que Hibernate
  compare la versión que se leyó al principio.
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
- Ubica las pruebas unitarias en el módulo que prueban, y las que arrancan Quarkus, en `boot`, que reúne todos los
  módulos: HTTP en `boot.rest`, persistencia en `boot.mariadb` y contratos en `boot.contrato`.
- Comparte los datos de prueba entre módulos con un `test-jar` que incluya solo esas clases, como `PersonaDatos` en
  `application` y `PersonaEntityDatos` en `adapter-out-mariadb`.
- Mantén `ArquitecturaTest` y `ContratoOpenApiTest` como comprobaciones de capas y contratos. Para un cambio
  funcional, cubre el caso principal y los errores o regresiones que correspondan al cambio.
- Antes de integrar cambios de código, API, migraciones o compilación, ejecuta `clean verify` con el wrapper
  y Docker disponible. JaCoCo exige cobertura mínima del 80 % de líneas por paquete de servicio.
  Consulta el informe conjunto en `boot/target/site/jacoco-aggregate`.
- Para cambios únicamente documentales, valida el formato, los enlaces y las rutas. Registra en el PR
  qué verificaste y cualquier comprobación pendiente.
