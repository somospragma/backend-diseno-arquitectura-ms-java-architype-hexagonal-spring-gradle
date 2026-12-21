# Glosario de Dominio (Lenguaje Ubicuo)

Vocabulario compartido entre negocio y código (NOM-O-008). Los nombres del código reflejan este glosario.

| Término | Definición |
|---------|------------|
| Bounded context Accounts | Contexto delimitado de este microservicio (un micro = un contexto). Paquetes `...model.accounts`, `...ports.accounts`, `...usecase.accounts`. |
| Account | Agregado raíz del contexto Accounts: cuenta de un titular con tipo, saldo, estado y datos de contacto (email es PII). Dueña de sus invariantes. |
| AggregateRoot | Base DDD (`model.shared`) de las raíces de agregado: acumula eventos de dominio (`registerEvent`) y los entrega una sola vez (`pullEvents`). |
| Entity | Base DDD de entidades: igualdad por identidad (id). |
| Value Object | Objeto inmutable autovalidado, comparado por valor (`record` que implementa `ValueObject`): `AccountId`, `EmailAddress`, `Money`, `CurrencyCode`, `MonetaryAmount`, `Iban`, `Bic`. |
| Account Type | Clasificación de la cuenta (SAVINGS, CHECKING). |
| Account Status | Estado del ciclo de vida: ACTIVE, INACTIVE, FROZEN, BLOCKED, CLOSED. Una cuenta nueva siempre inicia ACTIVE. |
| Domain Event | Hecho de negocio ocurrido en un agregado: `AccountOpened` (ACCOUNT_CREATED), `AccountUpdated` (ACCOUNT_UPDATED), `AccountDeleted` (ACCOUNT_DELETED). |
| Account Event | Mensaje de integración / registro del historial de una cuenta (accountId, eventId, type, occurredAt). Se construye en infraestructura a partir de un Domain Event. |
| Repository | Puerto de persistencia de un agregado raíz (`IAccountRepository`): recibe y devuelve `Account`, nunca entidades internas. |
| Shared Kernel | Código común sin dependencias (`model.shared`, `model.exception`, `model.sensitive`): bases DDD, excepciones, catálogo de errores y value objects financieros. |
| CurrencyCode | Código de moneda ISO 4217 (3 letras mayúsculas, lista cerrada). Define los decimales de la unidad menor (2 por defecto; 0 JPY/KRW/CLP; 3 BHD/KWD). |
| MonetaryAmount | Importe decimal no negativo con su `CurrencyCode`; la escala máxima la fija la moneda. |
| Iban | Identificador de cuenta bancaria ISO 13616 (15-34 caracteres, dígitos de control, módulo 97). |
| Bic | Código de identificación bancaria ISO 9362 (8 u 11 caracteres). |
| Balance Statement | Estado de saldo de una cuenta a una fecha (perfil ISO 20022). Se emite como camt.053.001.13 (por defecto) o camt.053.001.08 (`iso20022.camt053.version`). |
| Credit Score | Puntaje crediticio consultado a un proveedor externo por `AccountId`. |
| Gateway | Puerto de salida del dominio hacia un sistema externo (nombre de dominio, nunca del sistema). |
| Use Case | Operación de negocio orquestada por la capa de aplicación, libre de framework. Nunca llama a otro Use Case. |
| BIAN Service Domain (CurrentAccount) | Dominio de servicio BIAN v14 que el perfil opcional BIAN expone; su Control Record es `CurrentAccountFacility` (ver `docs/bian.md`). |
