# Perfiles opcionales (BIAN v14 e ISO 20022)

Los perfiles se aplican sobre el ejemplo base (nombres del glosario, `Account`) y son **aislados y borrables**: el dominio
nunca los importa (regla ArchUnit `domainMustNotDependOnProfileAdapters`).

## Perfil BIAN v14 (`profile:bian`)

Contrato fijado: `contracts/bian/` (Service Domain `CurrentAccount`, release 14.0.0, commit y sha256 en `contracts/bian/SOURCE`).

Archivos del perfil:

| Ruta | Descripción |
|------|-------------|
| `infrastructure/entry-points/bian-api/` | Módulo con el entry point (4 rutas del CR `CurrentAccountFacility`) y sus tests de contrato |
| `contracts/bian/CurrentAccount.yaml`, `contracts/bian/asyncapi/CurrentAccount.yaml`, `contracts/bian/SOURCE` | Contratos oficiales fijados (no editar a mano) |
| `scripts/apply-bian-profile.py`, `scripts/test_apply_bian_profile.py` | Renombre del dominio a nombres BIAN (paso `--bian`) y su prueba |
| `scripts/bian-fetch.sh` | Descarga un commit del repositorio BIAN y regenera `SOURCE` con sha256 |
| `docs/bian.md` | Mapa operación/ruta/caso de uso, BQs no implementados, fuente y cómo actualizarla |
| `settings.gradle.kts` (línea `:infrastructure:entry-points:bian-api`) / `pom.xml` (`<module>bian-api</module>`) | Registro del módulo (marcado `profile:bian`) |
| `application/app-service` (build) | Dependencia opcional: Gradle la agrega solo si el módulo existe; Maven la activa con el perfil `bian` por presencia del archivo |

Activar: el módulo ya está registrado. Para nombres BIAN en el dominio: `python3 scripts/apply-bian-profile.py` (ver `docs/bian.md`).

Borrar: eliminar `infrastructure/entry-points/bian-api/`, `contracts/bian/`, `docs/bian.md`, `scripts/*bian*`, y quitar la línea del módulo
(`settings.gradle.kts` o el `<module>` en el `pom.xml` raíz). No hay cambios en el dominio.

## Perfil ISO 20022 (`profile:iso20022`)

Mensaje de ejemplo saliente: **camt.053.001.13** (BankToCustomerStatement, versión por defecto) con prowide-iso20022
(`MxCamt05300113`). La **camt.053.001.08** (`MxCamt05300108`) sigue soportada para clientes CBPR+ que aún no migran.

Los campos que usa el arquetipo (`GrpHdr/MsgId`, `GrpHdr/CreDtTm`, `Stmt/Id`, `Stmt/Acct/Id/IBAN`, `Stmt/Bal` con
`Tp/CdOrPrtry/Cd`, `Amt@Ccy`, `CdtDbtInd`, `Dt/Dt`) son estructuralmente iguales en v13 y v08: solo cambian el namespace
(`urn:iso:std:iso:20022:tech:xsd:camt.053.001.13` vs `.08`) y los tipos envolventes de Prowide. Por eso hay **un solo
código parametrizado** por `Camt053Version` (no dos implementaciones).

| Ruta | Descripción |
|------|-------------|
| `infrastructure/driven-adapters/iso20022/` | Adaptador (capa anticorrupción): codec dominio <-> XML, adaptador del puerto y validador XSD |
| `domain/model/.../model/accounts/BalanceStatement.java` | VO `BalanceStatement(Iban, MonetaryAmount, LocalDate)` del contexto Accounts (perfil ISO) |
| `domain/ports/.../ports/accounts/IBalanceStatementGateway.java` | Puerto de salida para emitir el estado de saldo |
| `contracts/iso20022/` | XSD oficiales `camt.053.001.13.xsd` y `camt.053.001.08.xsd`, `SOURCE` (origen y sha256) y `README.md` (cómo actualizarlos) |
| `settings.gradle.kts` / `pom.xml` | Registro del módulo (marcado `profile:iso20022`) |

El VO `BalanceStatement` y el puerto quedan en el dominio porque forman parte del contexto; si borras el perfil puedes dejarlos
(no tienen dependencias) o eliminarlos junto con `BalanceStatementTest`.

Validación XSD (FIN-O-010): los XSD oficiales ya están versionados en `contracts/iso20022/` (ya no es una tarea humana).
El build los copia al classpath del módulo bajo `iso20022/xsd/` (Gradle: `processResources`; Maven: `<resources>`), el
validador carga el de la versión configurada desde el classpath y `Camt053OfficialXsdTest` valida el XML generado contra
v13 y v08. Solo se omite (`assumeTrue`) si el recurso faltara en el classpath. `Camt053ChecksumTest` comprueba que los
XSD coinciden con el sha256 declarado en `contracts/iso20022/SOURCE`.

Versión de camt.053: `iso20022.camt053.version` (`13` por defecto, `08`). Se valida al arrancar (`Camt053Properties`): un valor
no soportado impide el arranque. Prowide `SRU2025-10.4.0` (misma versión en Gradle y Maven) contiene `MxCamt05300113` y
`MxCamt05300108`; el codec usa Prowide para ambas versiones, sin mapeo por namespace sobre XML.

Borrar: eliminar `infrastructure/driven-adapters/iso20022/`, `contracts/iso20022/` y la línea del módulo.

Etapa 2 (futuro): generar las clases desde el XSD (JAXB `xjc`) en lugar de usar los tipos prowide.

## Configuración

| Propiedad | Default | Descripción |
|-----------|---------|-------------|
| `iso20022.camt053.version` | `13` | Versión de camt.053 a emitir y leer: `13` (por defecto) o `08`. Otro valor impide el arranque |
