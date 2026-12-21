"""Pruebas de scripts/apply-bian-profile.py sobre un arbol minimo temporal (unittest, stdlib)."""
import importlib.util
import tempfile
import unittest
from pathlib import Path

SCRIPT = Path(__file__).with_name("apply-bian-profile.py")
spec = importlib.util.spec_from_file_location("apply_bian_profile", SCRIPT)
profile = importlib.util.module_from_spec(spec)
spec.loader.exec_module(profile)

PKG = "co/com/pragma/accounts"


def write(root: Path, rel: str, text: str = "") -> None:
    path = root / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")


def make_tree(root: Path) -> None:
    write(root, f"domain/model/src/main/java/{PKG}/model/accounts/account/Account.java",
          "package co.com.pragma.accounts.model.accounts.account;\npublic final class Account {}\n")
    write(root, f"domain/model/src/main/java/{PKG}/model/accounts/AccountEvent.java",
          "package co.com.pragma.accounts.model.accounts;\nrecord AccountEvent(String accountId) {}\n")
    write(root, f"domain/ports/src/main/java/{PKG}/ports/accounts/IAccountRepository.java",
          "package co.com.pragma.accounts.ports.accounts;\n"
          "import co.com.pragma.accounts.model.accounts.account.Account;\ninterface IAccountRepository { Account save(Account a); }\n")
    write(root, f"domain/usecases/src/main/java/{PKG}/usecase/accounts/CreateAccountUseCase.java",
          "package co.com.pragma.accounts.usecase.accounts;\nclass CreateAccountUseCase { String m = \"Account\"; }\n")
    write(root, f"infrastructure/entry-points/rest/src/main/java/{PKG}/infrastructure/entrypoint/AccountController.java", "class AccountController {}\n")
    write(root, "infrastructure/entry-points/bian-api/build.gradle.kts", "// bian\n")
    write(root, "contracts/bian/CurrentAccount.yaml", "Account: keep\n")
    write(root, "docs/glosario.md", "# Glosario\n")


class ApplyBianProfileTest(unittest.TestCase):
    def setUp(self):
        self._tmp = tempfile.TemporaryDirectory()
        self.root = Path(self._tmp.name)
        make_tree(self.root)

    def tearDown(self):
        self._tmp.cleanup()

    def test_dry_run_lists_changes_without_touching_disk(self):
        self.assertEqual(profile.main(["--root", str(self.root), "--dry-run"]), 0)
        self.assertTrue((self.root / f"domain/model/src/main/java/{PKG}/model/accounts/account/Account.java").exists())
        self.assertFalse((self.root / profile.MARKER).exists())

    def test_apply_renames_packages_files_and_identifiers(self):
        self.assertEqual(profile.main(["--root", str(self.root)]), 0)
        agg = self.root / f"domain/model/src/main/java/{PKG}/model/currentaccount/currentaccountfacility/CurrentAccountFacility.java"
        self.assertTrue(agg.exists())
        self.assertIn("package co.com.pragma.accounts.model.currentaccount.currentaccountfacility;", agg.read_text())
        self.assertIn("class CurrentAccountFacility", agg.read_text().replace("final class", "class"))
        repo = self.root / f"domain/ports/src/main/java/{PKG}/ports/currentaccount/ICurrentAccountFacilityRepository.java"
        self.assertIn("CurrentAccountFacility save(CurrentAccountFacility a)", repo.read_text())
        usecase = self.root / f"domain/usecases/src/main/java/{PKG}/usecase/currentaccount/InitiateCurrentAccountFacilityUseCase.java"
        self.assertTrue(usecase.exists())
        # AccountEvent no es un token del mapa: conserva el nombre, solo cambia el paquete.
        event = self.root / f"domain/model/src/main/java/{PKG}/model/currentaccount/AccountEvent.java"
        self.assertTrue(event.exists())
        self.assertFalse((self.root / f"domain/model/src/main/java/{PKG}/model/accounts").exists())

    def test_contracts_are_never_rewritten(self):
        profile.main(["--root", str(self.root)])
        self.assertEqual((self.root / "contracts/bian/CurrentAccount.yaml").read_text(), "Account: keep\n")

    def test_rest_entry_point_removed_unless_keep_rest(self):
        profile.main(["--root", str(self.root)])
        controller = self.root / f"infrastructure/entry-points/rest/src/main/java/{PKG}/infrastructure/entrypoint/AccountController.java"
        self.assertFalse(controller.exists())

    def test_keep_rest_preserves_controller(self):
        profile.main(["--root", str(self.root), "--keep-rest"])
        controller = self.root / f"infrastructure/entry-points/rest/src/main/java/{PKG}/infrastructure/entrypoint/AccountController.java"
        self.assertTrue(controller.exists())

    def test_is_idempotent(self):
        self.assertEqual(profile.main(["--root", str(self.root)]), 0)
        before = sorted(p.relative_to(self.root).as_posix() for p in self.root.rglob("*"))
        self.assertEqual(profile.main(["--root", str(self.root)]), 0)
        after = sorted(p.relative_to(self.root).as_posix() for p in self.root.rglob("*"))
        self.assertEqual(before, after)

    def test_fails_with_clear_message_when_structure_is_missing(self):
        (self.root / "infrastructure/entry-points/bian-api/build.gradle.kts").unlink()
        self.assertEqual(profile.main(["--root", str(self.root), "--check"]), 2)

    def test_check_passes_on_expected_structure(self):
        self.assertEqual(profile.main(["--root", str(self.root), "--check"]), 0)


if __name__ == "__main__":
    unittest.main()
