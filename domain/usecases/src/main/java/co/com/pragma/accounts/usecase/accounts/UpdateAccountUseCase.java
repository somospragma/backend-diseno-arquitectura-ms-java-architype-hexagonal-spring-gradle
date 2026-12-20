package co.com.pragma.accounts.usecase.accounts;

import co.com.pragma.accounts.model.accounts.AccountCommand;
import co.com.pragma.accounts.model.accounts.AccountNotFoundException;
import co.com.pragma.accounts.model.accounts.account.Account;
import co.com.pragma.accounts.model.accounts.account.AccountId;
import co.com.pragma.accounts.model.accounts.account.EmailAddress;
import co.com.pragma.accounts.model.accounts.account.Money;
import co.com.pragma.accounts.ports.accounts.IAccountRepository;
import co.com.pragma.accounts.ports.accounts.IDomainEventPublisher;
import lombok.RequiredArgsConstructor;

/**
 * Reemplazo total de una cuenta existente (HTTP PUT). Idempotente: aplicar la
 * misma peticion N veces deja el mismo estado. El agregado conserva id, estado
 * y fecha de creacion. Falla con 404 si no existe.
 */
@RequiredArgsConstructor
public class UpdateAccountUseCase {

    private final IAccountRepository accountRepository;
    private final IDomainEventPublisher eventPublisher;

    public Account execute(String id, AccountCommand command) {
        Account account = accountRepository.findById(AccountId.of(id))
            .orElseThrow(() -> new AccountNotFoundException(id));
        account.replace(
            command.holderName(),
            EmailAddress.of(command.email()),
            command.accountType(),
            Money.of(command.balance()));
        Account saved = accountRepository.save(account);
        eventPublisher.publishAll(account.pullEvents());
        return saved;
    }
}
