# ADR 0003: DDD táctico (agregado, eventos de dominio y repositorio por agregado)

## Estado

Aceptado.

## Contexto

El modelo de dominio eran clases/records anémicos con Lombok (`Account` con `@Data`/`@Builder`): sin invariantes,
con la lógica de negocio dispersa en los casos de uso y con los eventos construidos a mano (o no emitidos).
El Framework de Madurez Backend exige DDD (ARQ-O-007, ARQ-O-009..018) y value objects financieros (FIN-O-001..).

## Decisión

- **Un microservicio = un bounded context** (`accounts`) con un agregado raíz (`Account`). Paquetes:
  `model.accounts.account` (agregado, VOs, eventos), `model.accounts` (tipos del contexto: criterios, comandos,
  mensajes), `ports.accounts`, `usecase.accounts` y shared kernel en `model.shared` (+ `model.exception`, `model.sensitive`).
- **Agregado rico**: `Account` extiende `AggregateRoot<AccountId>`, constructor privado, fábricas `open(...)`
  (registra `AccountOpened`) y `restore(...)` (rehidrata sin eventos), métodos de negocio `replace`, `applyPatch`
  y `delete`, sin setters y sin Lombok/Spring/JPA en `domain/model`.
- **Value objects** inmutables y autovalidados (`record` + `ValueObject`): `AccountId`, `EmailAddress`, `Money`
  (no negativo, máximo 2 decimales), `AccountStatus` (enum) y, en el kernel, `CurrencyCode`, `MonetaryAmount`, `Iban`, `Bic`.
- **Eventos de dominio** `AccountOpened`/`AccountUpdated`/`AccountDeleted` con `type` estable
  (`ACCOUNT_CREATED`/`ACCOUNT_UPDATED`/`ACCOUNT_DELETED`) para no romper el contrato de mensajes. Los casos de uso
  guardan el agregado y SOLO después entregan `pullEvents()` al puerto `IDomainEventPublisher`; el mapeo evento de
  dominio -> mensaje de integración (`AccountEvent`) vive en infraestructura (`DomainEventPublisherAdapter`).
- **Outbox**: el arquetipo no tiene infraestructura de outbox. Se publica después de guardar con éxito y se documenta la
  brecha MSG-BP-005 (publicación no transaccional con la escritura). Introducir un outbox queda como evolución.
- **Repositorio por agregado**: `IAccountGateway` renombrado a `IAccountRepository` (recibe/devuelve `Account`,
  ids como `AccountId`). Las búsquedas paginadas se quedan en el repositorio.
- **Referencias por ID**: el score crediticio se consulta por `AccountId` en un puerto de salida.
- **Tests de arquitectura** (`DddArchitectureTest`): VOs inmutables, raíces sin setters ni referencias a otras raíces,
  repositorios solo con raíces, contextos independientes, entidades internas encapsuladas y casos de uso que nunca
  llaman a otros casos de uso.
- **Excepción Flat (ARQ-O-018)**: un servicio CRUD simple (< 3 endpoints) puede usar la arquitectura Flat
  (Controller -> Service -> Repository) sin agregados; este arquetipo NO es esa excepción (tiene reglas de negocio,
  eventos y varios casos de uso).
- El ejemplo base **no usa nombres BIAN**: usa los del glosario (`Account`). El perfil BIAN es opcional y renombra
  con `scripts/apply-bian-profile.py` (ver `docs/bian.md` y `docs/profiles.md`).

## Consecuencias

- (+) Invariantes en un solo lugar y probables sin infraestructura; eventos consistentes con el estado guardado.
- (+) El dominio queda libre de Lombok/Spring/JPA y con reglas de arquitectura ejecutables.
- (−) Cambio de comportamiento menor y documentado: el saldo rechaza valores negativos o con más de 2 decimales y el
  estado solo acepta `ACTIVE/INACTIVE/FROZEN/BLOCKED/CLOSED` (antes cualquier texto); un PUT conserva el estado.
- (−) La publicación de eventos no es transaccional (brecha MSG-BP-005) hasta introducir un outbox.
