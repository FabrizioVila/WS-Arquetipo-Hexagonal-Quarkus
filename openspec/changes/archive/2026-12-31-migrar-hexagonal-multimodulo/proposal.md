# Propuesta: migrar a hexagonal multimódulo

## Why

El servicio es un MVC en un solo módulo. El caso de uso depende de JPA y todas las capas comparten las mismas
dependencias, así que solo las pruebas de arquitectura impiden mezclar HTTP, negocio y persistencia. Separarlo en
módulos hace que el compilador proteja esos límites y permite añadir otro motor implementando los mismos puertos.

## What Changes

- El POM raíz pasa a ser padre de `domain`, `application`, `adapter-in-rest`, `adapter-out-mariadb` y `boot`.
  Cada módulo declara solo las dependencias que necesita.
- `PersonaService` implementa un puerto de entrada y usa un puerto de salida sin tipos JPA.
- El adaptador de MariaDB traduce los errores de Hibernate y REST los convierte en respuestas HTTP.
- `CodigoError` se divide en un catálogo de negocio en `domain` y otro de protocolo en `adapter-in-rest`.
- Las pruebas se reubican, `ArquitecturaTest` comprueba las reglas hexagonales y se actualizan `AGENTS.md`,
  README, Docker, `.dockerignore` y Compose.

Se conservan el contrato OpenAPI 2.0.0, las rutas, los códigos de error, el SQL, las migraciones, el control de
versión, las transacciones, los logs, las métricas y las trazas.

Fuera de alcance: renombrar `mvc-persona-service`, `mvcbase` o `com.empresa.mvcbase`, crear un módulo PostgreSQL
y añadir endpoints, validaciones o funcionalidades.

## Capabilities

### New Capabilities

Ninguna. Es una refactorización sin cambios de comportamiento, por lo que `.openspec.yaml` declara `skip_specs: true`.

### Modified Capabilities

Ninguna.

## Impact

- **Código:** cambian los módulos y subpaquetes de casi todas las clases. Los nombres de logger cambian con ellos.
- **Consumidores de la API y datos:** sin impacto.
- **Compilación:** se añade `jandex-maven-plugin`. El empaquetado pasa a `boot/target/quarkus-app`.
- **Desarrollo local:** cambia el comando de `quarkus:dev`. El archivo personal `dev-local.cmd`, ignorado por Git,
  debe ajustarse en cada equipo.
