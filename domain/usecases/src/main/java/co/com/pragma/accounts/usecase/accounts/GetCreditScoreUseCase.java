package co.com.pragma.accounts.usecase.accounts;

import co.com.pragma.accounts.model.accounts.AccountNotFoundException;
import co.com.pragma.accounts.model.accounts.CreditScore;
import co.com.pragma.accounts.model.accounts.account.AccountId;
import co.com.pragma.accounts.ports.accounts.IAccountRepository;
import co.com.pragma.accounts.ports.accounts.ICreditScoreGateway;
import lombok.RequiredArgsConstructor;

/**
 * Consulta el score crediticio de una cuenta existente. Valida que la cuenta
 * exista (404 de negocio) antes de llamar al servicio externo resiliente. El
 * servicio externo se consulta solo por AccountId (sin cargar el agregado).
 */
@RequiredArgsConstructor
public class GetCreditScoreUseCase {

    private final IAccountRepository accountRepository;
    private final ICreditScoreGateway creditScoreGateway;

    public CreditScore execute(String accountId) {
        AccountId id = AccountId.of(accountId);
        if (!accountRepository.existsById(id)) {
            throw new AccountNotFoundException(accountId);
        }
        return creditScoreGateway.getScore(id);
    }
}
