package co.com.pragma.accounts.usecase.accounts;

import co.com.pragma.accounts.model.accounts.AccountNotFoundException;
import co.com.pragma.accounts.model.accounts.account.Account;
import co.com.pragma.accounts.model.accounts.account.AccountId;
import co.com.pragma.accounts.ports.accounts.IAccountRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;

/**
 * Consulta de cuentas. Lanza AccountNotFoundException (negocio -> 404) cuando
 * el id no existe. El listado es paginado (page/size) para no exponer full scans.
 */
@RequiredArgsConstructor
public class GetAccountUseCase {

    private final IAccountRepository accountRepository;

    public Account execute(String id) {
        return accountRepository.findById(AccountId.of(id))
            .orElseThrow(() -> new AccountNotFoundException(id));
    }

    public List<Account> findAll(int page, int size) {
        return accountRepository.findAll(page, size);
    }
}
