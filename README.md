# accounts-service (Artefacto showcase — Java Spring MVC / Gradle)

Microservicio imperativo (blocking) de referencia de Pragma que cumple **punto a punto** el Framework de Madurez Backend (Obligatorios + Best Practice). Un desarrollador puede clonarlo, correrlo y usarlo como base o como muestra del "cómo se hace" cada práctica en el stack `java-spring`.

## Información General

- **Framework**: Spring Boot 4.x (Spring MVC, thread-per-request, Tomcat)
- **Lenguaje**: Java 21
- **Build**: Gradle multi-módulo (Kotlin DSL) con version catalog
- **Arquitectura**: Hexagonal (puertos y adaptadores)
- **Persistencia**: JPA / Hibernate (PostgreSQL; H2 en tests)
- **HTTP saliente**: `RestClient` (nunca `RestTemplate` ni `WebClient`)
- **Null-safety**: JSpecify (`@NullMarked` por paquete de dominio)
- **Paquete base**: `co.com.pragma.accounts`
- **Cobertura**: gate de 90% de línea (JaCoCo) enganchado a `check`

## Comandos

```bash
./gradlew test                              # tests unitarios + integración
./gradlew check                             # tests + gate de cobertura 90% + arch tests
./gradlew jacocoRootReport                  # reporte de cobertura unificado (build/reports/jacoco)
./gradlew jacocoRootCoverageVerification    # gate de cobertura (falla si < 90%)
./gradlew :domain:model:pitest :domain:usecases:pitest  # mutation testing del dominio
./gradlew :application:app-service:bootRun  # ejecutar el servicio
```

## Estructura

```
accounts-service/
├── domain/
│   ├── model/         # shared kernel (AggregateRoot, VOs financieros), accounts/account (agregado Account,
│   │                  #   VOs, eventos), excepciones (RFC7807 code/metadata), @Sensitive — sin Lombok/Spring/JPA
│   ├── ports/         # ports.accounts: IAccountRepository, IDomainEventPublisher, ICreditScoreGateway...
│   └── usecases/      # usecase.accounts: Create/Get/Update/Patch/Delete/Search/GetCreditScore UseCase (sin Spring)
├── infrastructure/
│   ├── entry-points/rest/             # @RestController + DTOs record + MapStruct
│   │                                  #   + @RestControllerAdvice RFC7807 + security headers + validación
│   ├── entry-points/bian-api/         # [perfil BIAN] 4 rutas del CR CurrentAccountFacility (/bian/v14/...)
│   ├── driven-adapters/
│   │   ├── persistence/               # JPA/Hibernate, paginación con tope (Pageable)
│   │   ├── iso20022/                  # [perfil ISO 20022] camt.053.001.13 (por defecto) o .08 con prowide-iso20022
│   │   └── external-service-client-api/  # RestClient resiliente (timeout+retry+CB+bulkhead)
│   └── helpers/       # CorrelationFilter (MDC), DataMasker, AesGcmCipher
├── contracts/         # bian/ (OpenAPI + AsyncAPI fijados, SOURCE con sha256), iso20022/ (XSD oficiales v13 y v08 con SOURCE sha256)
├── scripts/           # apply-bian-profile.py, bian-fetch.sh
└── application/app-service/  # MainApplication, UseCasesConfig, config, application.yml, logback-spring.xml
```

## API

| Método | Ruta | Descripción |
|--------|------|-------------|
| `POST` | `/api/v1/accounts` | Crea una cuenta (201) |
| `GET` | `/api/v1/accounts/{id}` | Obtiene una cuenta (404 si no existe) |
| `GET` | `/api/v1/accounts?page=&size=` | Lista paginada (tope duro de 100) |
| `GET` | `/api/v1/accounts/{id}/credit-score` | Score crediticio (servicio externo resiliente) |
| `DELETE` | `/api/v1/accounts/{id}` | Elimina una cuenta (204) |

| `PUT` | `/api/v1/accounts/{id}` | Reemplazo total (conserva estado y fecha de creación) |
| `PATCH` | `/api/v1/accounts/{id}` | Actualización parcial (`status` ∈ ACTIVE, INACTIVE, FROZEN, BLOCKED, CLOSED) |
| `QUERY` | `/api/v1/accounts/search` | Búsqueda por criterios |

## Modelo de dominio (DDD)

Un microservicio = un bounded context (**Accounts**) con un agregado raíz (**Account**). Ver `docs/adr/0003-ddd-tactico.md` y `docs/glosario.md`.

| Contexto | Agregado | Operaciones (caso de uso -> método del agregado) | Eventos de dominio (type) |
|----------|----------|--------------------------------------------------|---------------------------|
| Accounts | Account | `CreateAccountUseCase` -> `Account.open` | `AccountOpened` (ACCOUNT_CREATED) |
| | | `UpdateAccountUseCase` -> `replace`; `PatchAccountUseCase` -> `applyPatch` | `AccountUpdated` (ACCOUNT_UPDATED) |
| | | `DeleteAccountUseCase` -> `delete` | `AccountDeleted` (ACCOUNT_DELETED) |
| | | `GetAccountUseCase`, `SearchAccountsUseCase`, `GetCreditScoreUseCase` (consultas) | — |

- Paquetes: `model.accounts.account` (agregado, VOs, eventos), `model.accounts` (comandos, criterios, mensajes), `model.shared` (kernel), `ports.accounts`, `usecase.accounts`.
- Los casos de uso guardan el agregado y después publican `pullEvents()` con `IDomainEventPublisher` (brecha MSG-BP-005: sin outbox transaccional).
- `DddArchitectureTest` (ArchUnit) hace cumplir VOs inmutables, raíces sin setters, repositorios por agregado y contextos independientes.

## Perfiles opcionales

Aislados y borrables (el dominio nunca los importa). Detalle, archivos exactos y pasos para borrarlos en `docs/profiles.md`.

- **BIAN v14** (`infrastructure/entry-points/bian-api`, `contracts/bian`, `docs/bian.md`): expone solo las 4 rutas del CR `CurrentAccountFacility` bajo `/bian/v14`. Test de contrato: checksum, rutas, schemas y canales de eventos. `python3 scripts/apply-bian-profile.py --root <copia> --dry-run` renombra el dominio a nombres BIAN.
- **ISO 20022** (`infrastructure/driven-adapters/iso20022`): emite `camt.053.001.13` por defecto y `camt.053.001.08` si `iso20022.camt053.version=08` (prowide-iso20022), con round-trip por propiedades (jqwik) para ambas versiones. Los XSD oficiales están versionados en `contracts/iso20022/` (sha256 en `SOURCE`, procedimiento de actualización en su `README.md`), se copian al classpath en el build y el XML generado se valida contra ellos en los tests.
- Activar/quitar: la línea del módulo en `settings.gradle.kts` (marcada `profile:bian` / `profile:iso20022`).

## Variables de Entorno

| Variable | Descripción | Default |
|----------|-------------|---------|
| `SERVICE_NAME` | Nombre del servicio | `accounts-service` |
| `SERVER_PORT` | Puerto HTTP | `8080` |
| `DB_URL` / `DB_USER` / `DB_PASSWORD` | JDBC PostgreSQL (JPA) | — |
| `CREDIT_SCORE_URL` | Servicio externo de score | `https://credit-score.internal` |

## Prácticas del Framework de Madurez cubiertas

- **Errores**: RFC 7807 (`ProblemDetail`) + extensiones `code`/`metadata`/`traceId`; negocio vs técnico; nunca expone internals.
- **API**: métodos y códigos HTTP correctos, paginación con tope, OpenAPI (springdoc), headers de seguridad.
- **Seguridad**: validación de entrada (Bean Validation), headers de seguridad, no-leak de errores en 5xx.
- **Datos sensibles**: `@Sensitive`, masking en logs y respuestas, AES-256-GCM.
- **Resiliencia**: timeout (RestClient) + retry (backoff+jitter) + circuit breaker + bulkhead (resilience4j) en el cliente externo.
- **Observabilidad**: logs JSON, correlation id (MDC), health liveness/readiness, métricas Prometheus.
- **Config**: externalizada, perfiles (dev/prod), validada al arranque (fail fast).
- **Calidad**: pirámide de tests (unit + slice + integración), ArchUnit, cobertura 90% gate, PIT en dominio.

Ver `docs/` para catálogo de errores, ADRs, threat model, glosario (`docs/glosario.md`), perfiles (`docs/profiles.md`) y runbook.

## Notas del Artefacto

- Estándar imperativo: usa `@RestController`, JPA, `RestClient` y Tomcat. **Nunca** `WebClient` (es de WebFlux) ni `RestTemplate` (deprecated). ArchUnit lo verifica.
- Los use cases son clases Java planas (sin `@Service`/`@Component`); se auto-registran vía `UseCasesConfig` por convención de nombre (`^.+UseCase$`).
- Los tests corren sin Docker (H2 en memoria). Testcontainers queda configurado para su ejecución en CI con infraestructura real.
