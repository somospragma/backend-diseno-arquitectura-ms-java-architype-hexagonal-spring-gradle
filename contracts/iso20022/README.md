# Contratos ISO 20022

Esquemas XSD oficiales de **camt.053** (BankToCustomerStatement) versionados con su checksum. Ya no es una tarea manual
(HUMAN TASK): los archivos están en el repositorio y el build los usa tal cual.

| Archivo | Versión | Rol |
|---------|---------|-----|
| `camt.053.001.13.xsd` | v13 | Versión **por defecto** (`iso20022.camt053.version=13`) |
| `camt.053.001.08.xsd` | v08 | Soportada para clientes CBPR+ (`iso20022.camt053.version=08`) |
| `SOURCE` | | Origen (archivo de ISO 20022 Message Definitions) y `sha256` de cada XSD, mismo estilo que `contracts/bian/SOURCE` |

## Cómo se usan

- El módulo `infrastructure/driven-adapters/iso20022` copia `camt.053.001.*.xsd` al classpath bajo `iso20022/xsd/`
  (Gradle: `processResources`; Maven: `<resources>` apuntando a `../../../contracts/iso20022`). Esta carpeta es la **única
  fuente**: no se duplican los XSD en `src/main/resources`.
- El validador carga del classpath el XSD de la versión configurada. Si el recurso falta, el arranque falla (fail fast).
- `Camt053OfficialXsdTest` valida el XML generado contra v13 y v08. Solo se omite si el XSD no está en el classpath.
- `Camt053ChecksumTest` compara el sha256 de cada XSD con el declarado en `SOURCE` (y el recurso del classpath con el
  archivo versionado). Si alguien edita un XSD sin actualizar `SOURCE`, el test falla.

## Cómo actualizar un XSD (nueva versión o corrección)

1. Descargar el paquete oficial desde https://www.iso20022.org/iso-20022-message-definitions (grupo "Cash Management (camt)",
   archivo Bank-to-Customer Cash Management) y extraer `camt.053.001.NN.xsd`. iso20022.org bloquea las descargas
   automáticas: se hace desde el navegador.
2. Copiar el archivo a `contracts/iso20022/camt.053.001.NN.xsd` (nombre exacto, sin modificar el contenido).
3. Calcular el hash: `shasum -a 256 contracts/iso20022/camt.053.001.NN.xsd`.
4. Actualizar la entrada correspondiente en `SOURCE` (`archive`, `sha256`; agregar una entrada nueva si es otra versión).
5. Si es una versión nueva de camt.053: agregarla a `Camt053Version`, y en `BalanceStatementCamt053Codec` / `Camt053Mapper` los
   tipos envolventes de Prowide (comprobar antes que el `pw-iso20022` fijado contiene `MxCamt053001NN`).
6. Ejecutar los tests del módulo `iso20022`.
