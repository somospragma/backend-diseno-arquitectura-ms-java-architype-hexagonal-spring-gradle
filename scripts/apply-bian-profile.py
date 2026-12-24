#!/usr/bin/env python3
"""Aplica el perfil BIAN (renombre a nombres del Service Domain CurrentAccount).

Opera sobre una COPIA del arquetipo (--root). Solo stdlib de Python 3.

  * Renombra contexto (Accounts -> CurrentAccount) y agregado (Account ->
    CurrentAccountFacility) en paquetes, carpetas, archivos e identificadores
    usando un mapa EXPLICITO de tokens (no es un replace ciego de "Account").
  * Deja el modulo BIAN como entry point principal: elimina los controladores,
    DTOs y tests del API REST simple (/api/v1/accounts) salvo --keep-rest.
  * Anade una nota al glosario. Es idempotente (marca .bian-profile-applied) y
    falla con un mensaje claro si no encuentra la estructura esperada.

Uso:
  python3 scripts/apply-bian-profile.py --root DIR [--dry-run] [--check] [--keep-rest]
"""
from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path

MARKER = ".bian-profile-applied"
PKG = "co/com/pragma/accounts"

# Archivos que deben existir para considerar que es el arquetipo esperado.
EXPECTED = [
    f"domain/model/src/main/java/{PKG}/model/accounts/account/Account.java",
    f"domain/ports/src/main/java/{PKG}/ports/accounts/IAccountRepository.java",
    f"domain/usecases/src/main/java/{PKG}/usecase/accounts/CreateAccountUseCase.java",
]
# El modulo BIAN debe estar presente (Gradle o Maven).
BIAN_MODULE_FILES = [
    "infrastructure/entry-points/bian-api/build.gradle.kts",
    "infrastructure/entry-points/bian-api/pom.xml",
]

# Paquetes (orden importa: primero el mas especifico).
PACKAGE_MAP = [
    ("model.accounts.account", "model.currentaccount.currentaccountfacility"),
    ("model.accounts", "model.currentaccount"),
    ("ports.accounts", "ports.currentaccount"),
    ("usecase.accounts", "usecase.currentaccount"),
]

# Identificadores exactos (palabra completa). Ajustar si cambian los nombres del arquetipo.
TOKEN_MAP = {
    "CreateAccountUseCase": "InitiateCurrentAccountFacilityUseCase",
    "UpdateAccountUseCase": "UpdateCurrentAccountFacilityUseCase",
    "GetAccountUseCase": "RetrieveCurrentAccountFacilityUseCase",
    "PatchAccountUseCase": "ControlCurrentAccountFacilityUseCase",
    "IAccountRepository": "ICurrentAccountFacilityRepository",
    "AccountOpened": "CurrentAccountFacilityInitiated",
    "AccountUpdated": "CurrentAccountFacilityUpdated",
    "AccountDeleted": "CurrentAccountFacilityDeleted",
    "AccountNotFoundException": "CurrentAccountFacilityNotFoundException",
    "AccountPatchCommand": "CurrentAccountFacilityPatchCommand",
    "AccountCommand": "CurrentAccountFacilityCommand",
    "AccountStatus": "CurrentAccountFacilityStatus",
    "AccountId": "CurrentAccountFacilityId",
    "Account": "CurrentAccountFacility",
}

# API REST simple que se elimina (rutas relativas a --root) salvo --keep-rest.
REST_FILES = [
    "infrastructure/entry-points/rest/src/main/java/{pkg}/infrastructure/entrypoint/AccountController.java",
    "infrastructure/entry-points/rest/src/main/java/{pkg}/infrastructure/entrypoint/AccountQueryRouter.java",
    "infrastructure/entry-points/rest/src/main/java/{pkg}/infrastructure/entrypoint/AccountRestMapper.java",
    "infrastructure/entry-points/rest/src/main/java/{pkg}/infrastructure/entrypoint/AccountRequest.java",
    "infrastructure/entry-points/rest/src/main/java/{pkg}/infrastructure/entrypoint/AccountPatchRequest.java",
    "infrastructure/entry-points/rest/src/main/java/{pkg}/infrastructure/entrypoint/AccountResponse.java",
    "infrastructure/entry-points/rest/src/main/java/{pkg}/infrastructure/entrypoint/AccountSearchRequest.java",
    "infrastructure/entry-points/rest/src/test/java/{pkg}/infrastructure/entrypoint/AccountControllerTest.java",
    "application/app-service/src/test/java/{pkg}/entrypoint/AccountIntegrationTest.java",
]

SKIP_DIRS = {"build", "bin", "target", ".gradle", ".git", "coverage-report", "node_modules"}
TOKEN_RE = re.compile(r"\b(" + "|".join(sorted(TOKEN_MAP, key=len, reverse=True)) + r")\b")

# Literales de cadena (bloques de texto y "..."): su contenido no se renombra. Ahi viven los
# nombres oficiales del contrato BIAN (@JsonProperty("AccountStatus"), jsonPath("$.AccountStatus"))
# y los textos de los mensajes.
STRING_LITERAL_RE = re.compile(r'"""[\s\S]*?"""|"(?:\\.|[^"\\\n])*"')


def outside_strings(text, fn):
    """Aplica fn solo a los tramos fuera de literales de cadena."""
    out, last = [], 0
    for m in STRING_LITERAL_RE.finditer(text):
        out.append(fn(text[last:m.start()]))
        out.append(m.group(0))
        last = m.end()
    out.append(fn(text[last:]))
    return "".join(out)



class ProfileError(Exception):
    """Estructura inesperada o precondicion no cumplida."""


def iter_files(root: Path):
    for path in sorted(root.rglob("*")):
        if path.is_file() and not (set(path.relative_to(root).parts) & SKIP_DIRS):
            yield path


def rename_text(text: str) -> str:
    for old, new in PACKAGE_MAP:
        text = text.replace(f".{old}", f".{new}")
    return outside_strings(text, lambda part: TOKEN_RE.sub(lambda m: TOKEN_MAP[m.group(1)], part))


def rename_path(rel: Path) -> Path:
    posix = rel.as_posix()
    for old, new in PACKAGE_MAP:
        posix = posix.replace("/" + old.replace(".", "/") + "/", "/" + new.replace(".", "/") + "/")
    new_path = Path(posix)
    if new_path.suffix == ".java":
        stem = new_path.stem
        for old, new in TOKEN_MAP.items():
            if stem == old or stem == old + "Test":
                stem = new + stem[len(old):]
                break
        new_path = new_path.with_name(stem + ".java")
    return new_path


def check_preconditions(root: Path) -> None:
    missing = [p for p in EXPECTED if not (root / p).exists()]
    if missing:
        raise ProfileError(
            "No se encontro la estructura esperada del arquetipo java-spring (faltan: "
            + ", ".join(missing) + "). Ejecutalo sobre una copia del arquetipo sin modificar."
        )
    if not any((root / p).exists() for p in BIAN_MODULE_FILES):
        raise ProfileError("Falta el modulo infrastructure/entry-points/bian-api (perfil BIAN borrado?).")


def plan(root: Path, keep_rest: bool):
    """Devuelve (acciones_texto, operaciones). No toca disco."""
    removals = []
    if not keep_rest:
        for template in REST_FILES:
            path = root / template.format(pkg=PKG)
            if path.exists():
                removals.append(path)
    actions = [f"delete {p.relative_to(root).as_posix()}" for p in removals]
    moves = []
    for path in iter_files(root):
        if path in removals or path.name == MARKER:
            continue
        rel = path.relative_to(root)
        target_rel = rename_path(rel) if path.suffix == ".java" else rel
        text_changes = False
        if path.suffix == ".java":
            try:
                original = path.read_text(encoding="utf-8")
            except UnicodeDecodeError:
                continue
            text_changes = rename_text(original) != original
        if target_rel != rel:
            actions.append(f"move   {rel.as_posix()} -> {target_rel.as_posix()}")
        if text_changes:
            actions.append(f"edit   {target_rel.as_posix()}")
        if target_rel != rel or text_changes:
            moves.append((path, target_rel, text_changes))
    return actions, removals, moves


def apply(root: Path, removals, moves) -> None:
    for path in removals:
        path.unlink()
    for path, target_rel, text_changes in moves:
        target = root / target_rel
        content = path.read_text(encoding="utf-8") if text_changes else None
        if content is not None:
            content = rename_text(content)
        if target != path:
            target.parent.mkdir(parents=True, exist_ok=True)
            path.rename(target)
        if content is not None:
            target.write_text(content, encoding="utf-8")
    # Limpia carpetas vacias que dejo el renombre.
    for directory in sorted((p for p in root.rglob("*") if p.is_dir()), key=lambda p: len(p.parts), reverse=True):
        if not (set(directory.relative_to(root).parts) & SKIP_DIRS) and not any(directory.iterdir()):
            directory.rmdir()
    glossary = root / "docs" / "glosario.md"
    if glossary.exists():
        glossary.write_text(
            glossary.read_text(encoding="utf-8")
            + "\n## Perfil BIAN aplicado\n\n"
            "Contexto `CurrentAccount`, agregado `CurrentAccountFacility` (Control Record del Service Domain "
            "CurrentAccount de BIAN v14). Ver `docs/bian.md`.\n",
            encoding="utf-8",
        )
    (root / MARKER).write_text("BIAN profile applied\n", encoding="utf-8")


def main(argv=None) -> int:
    parser = argparse.ArgumentParser(description="Aplica el perfil BIAN (renombre a CurrentAccount).")
    parser.add_argument("--root", default=".", help="Raiz de la COPIA del arquetipo (default: .)")
    parser.add_argument("--dry-run", action="store_true", help="Lista los cambios sin aplicarlos")
    parser.add_argument("--check", action="store_true", help="Solo valida la estructura esperada")
    parser.add_argument("--keep-rest", action="store_true", help="Conserva el entry point REST simple")
    args = parser.parse_args(argv)
    root = Path(args.root).resolve()

    if (root / MARKER).exists():
        print("El perfil BIAN ya esta aplicado (idempotente): sin cambios.")
        return 0
    try:
        check_preconditions(root)
        if args.check:
            print("OK: estructura esperada encontrada.")
            if not args.dry_run:
                return 0
        actions, removals, moves = plan(root, args.keep_rest)
    except ProfileError as error:
        print(f"ERROR: {error}", file=sys.stderr)
        return 2

    if args.dry_run:
        print("\n".join(actions) if actions else "Sin cambios.")
        print(f"[dry-run] {len(actions)} cambios")
        return 0
    apply(root, removals, moves)
    print(f"Perfil BIAN aplicado: {len(actions)} cambios.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
