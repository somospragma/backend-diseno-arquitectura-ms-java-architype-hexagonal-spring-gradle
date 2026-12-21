#!/usr/bin/env bash
# Descarga CurrentAccount.yaml (OpenAPI) y asyncapi/CurrentAccount.yaml del repositorio bian-official/public en un commit
# dado y regenera contracts/bian/SOURCE con los sha256. Uso: scripts/bian-fetch.sh <commit>
set -euo pipefail

COMMIT="${1:?uso: scripts/bian-fetch.sh <commit>}"
RELEASE="release14.0.0"
BASE="https://raw.githubusercontent.com/bian-official/public/${COMMIT}/${RELEASE}"
OPENAPI_PATH="${RELEASE}/apis-iso20022_ext-ddd/oas3/yamls/CurrentAccount.yaml"
ASYNCAPI_PATH="${RELEASE}/apis-iso20022_ext-ddd/asyncapi-3.x/yamls/CurrentAccount.yaml"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
DEST="${ROOT}/contracts/bian"

sha256() { if command -v sha256sum >/dev/null 2>&1; then sha256sum "$1" | cut -d' ' -f1; else shasum -a 256 "$1" | cut -d' ' -f1; fi; }

mkdir -p "${DEST}/asyncapi"
curl --proto '=https' --tlsv1.2 -fsSL "${BASE}/apis-iso20022_ext-ddd/oas3/yamls/CurrentAccount.yaml" -o "${DEST}/CurrentAccount.yaml"
curl --proto '=https' --tlsv1.2 -fsSL "${BASE}/apis-iso20022_ext-ddd/asyncapi-3.x/yamls/CurrentAccount.yaml" -o "${DEST}/asyncapi/CurrentAccount.yaml"

cat > "${DEST}/SOURCE" <<SRC
repository: https://github.com/bian-official/public
license: Apache-2.0
release: 14.0.0
commit: ${COMMIT}
files:
  - path: ${OPENAPI_PATH}
    local: CurrentAccount.yaml
    sha256: $(sha256 "${DEST}/CurrentAccount.yaml")
  - path: ${ASYNCAPI_PATH}
    local: asyncapi/CurrentAccount.yaml
    sha256: $(sha256 "${DEST}/asyncapi/CurrentAccount.yaml")
SRC

echo "contracts/bian actualizado al commit ${COMMIT}. Ejecuta los tests de bian-api para ver diferencias."
