# Perfil BIAN v14 — Service Domain CurrentAccount

Fuente fijada (no se descarga en el build): `contracts/bian/` — release 14.0.0 del repositorio `bian-official/public`
(commit `d8f05a0ed600c6574f3d3bcaba031997900c03d8`, licencia Apache-2.0). Los sha256 están en `contracts/bian/SOURCE` y el
test `BianContractTest` los verifica.

## Service Domain y Control Record

- **Service Domain (SD)**: `CurrentAccount`.
- **Control Record (CR) implementado**: `CurrentAccountFacility` (agregado raíz del dominio: `Account` en el ejemplo base).
- **Behavior Qualifiers (BQs) no implementados**: AmountBlock, Booking, Charge, DebitandCredit, Deposit, Interest, IssuedDevice, Payment, Sweep.

## Operaciones (prefijo de montaje `/bian/v14`)

La ruta oficial es la parte posterior al prefijo; el test de contrato compara solo esa parte.

| Operación (operationId) | Método y ruta oficial | Caso de uso | Estado |
|-------------------------|-----------------------|-------------|--------|
| `CurrentAccountFacility/Initiate` | `POST /CurrentAccount/Initiate` | `CreateAccountUseCase` | Implementada |
| `CurrentAccountFacility/Update` | `PUT /CurrentAccount/{currentaccountid}/Update` | `PatchAccountUseCase` (actualización parcial) | Implementada |
| `CurrentAccountFacility/Control` | `PUT /CurrentAccount/{currentaccountid}/Control` | `PatchAccountUseCase` (solo estado) | Implementada |
| `CurrentAccountFacility/Retrieve` | `GET /CurrentAccount/{currentaccountid}/Retrieve` | `GetAccountUseCase` | Implementada |

Respuestas: el YAML oficial declara `200` en Initiate/Update/Control y `RetrieveCurrentAccountFacility` en Retrieve; el módulo
responde `200` con el subconjunto de `RetrieveCurrentAccountFacility`. Errores en RFC 7807 con los mismos códigos del servicio REST.

## Subconjunto de campos (nombres exactos del YAML)

| Campo BIAN | Schema oficial | Campo del dominio |
|------------|----------------|-------------------|
| `CurrentAccountNumber.Account` | `AccountIdentification.Account` | `Account.id` (solo en respuestas) |
| `CurrentAccountNumber.Name` | `AccountIdentification.Name` | `holderName` |
| `CustomerReference.ItemInventoryType` | `ItemInventory.ItemInventoryType` | `email` (PII, enmascarado en respuestas; el dominio no tiene id de cliente) |
| `AccountType.Currentaccounttypevalues` | `Currentaccounttypevalues` | `accountType` (texto libre; los valores BIAN son sugeridos) |
| `AccountStatus.Accountstatustypevalues` | `Accountstatustypevalues` | `status` |

Estado: `Enabled`=ACTIVE, `Disabled`=INACTIVE (y BLOCKED al leer), `Pending`=FROZEN, `Deleted`=CLOSED. `Proforma` se rechaza (400).
Limitación: el schema oficial `Balance` no tiene un campo de importe; Initiate abre la cuenta con saldo cero y Retrieve no expone el saldo.

## Eventos (AsyncAPI)

`AccountOpened` -> canal `CurrentAccountFacility/Created`; `AccountUpdated` -> `CurrentAccountFacility/Updated`
(`BianEventChannels`). `AccountDeleted` no tiene canal en el CR. El ejemplo no publica por esos canales; solo existe el mapeo y su test.

## Renombre a nombres BIAN (`scripts/apply-bian-profile.py`)

```bash
cp -r . /tmp/accounts-bian && python3 scripts/apply-bian-profile.py --root /tmp/accounts-bian --dry-run   # lista cambios
python3 scripts/apply-bian-profile.py --root /tmp/accounts-bian                                           # aplica
python3 scripts/apply-bian-profile.py --root /tmp/accounts-bian --keep-rest                               # conserva el entry point REST simple
python3 scripts/apply-bian-profile.py --root . --check                                                    # solo valida que el arquetipo tenga lo esperado
```

Mapa de renombre (identificadores exactos, no un replace ciego de "Account"): contexto `Accounts` -> `CurrentAccount`
(paquetes `...accounts` -> `...currentaccount`), agregado `Account` -> `CurrentAccountFacility` (paquete `...account` ->
`...currentaccountfacility`), `AccountId`, `AccountStatus`, `AccountCommand`, `AccountPatchCommand`, `AccountNotFoundException`,
`AccountOpened` -> `CurrentAccountFacilityInitiated`, `AccountUpdated`, `AccountDeleted`, `IAccountRepository` ->
`ICurrentAccountFacilityRepository`, `CreateAccountUseCase` -> `InitiateCurrentAccountFacilityUseCase`, `UpdateAccountUseCase`
-> `UpdateCurrentAccountFacilityUseCase`, `GetAccountUseCase` -> `RetrieveCurrentAccountFacilityUseCase`,
`PatchAccountUseCase` -> `ControlCurrentAccountFacilityUseCase`. Es idempotente (marca `.bian-profile-applied`) y falla con un
mensaje claro si no encuentra la estructura esperada. Sin `--keep-rest` elimina los controladores, DTOs y tests del API REST
simple (`/api/v1/accounts`) y deja el módulo BIAN como entry point principal.

## Actualizar la fuente

```bash
scripts/bian-fetch.sh <commit>   # descarga CurrentAccount.yaml y asyncapi/CurrentAccount.yaml y regenera contracts/bian/SOURCE
```

Después ejecuta los tests del módulo `bian-api`: `BianContractTest` indicará las diferencias de rutas, schemas y canales.
