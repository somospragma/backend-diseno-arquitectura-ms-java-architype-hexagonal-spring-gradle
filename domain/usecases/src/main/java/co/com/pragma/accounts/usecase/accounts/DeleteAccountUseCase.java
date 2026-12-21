package co.com.pragma.accounts.usecase.accounts;

import co.com.pragma.accounts.model.accounts.AccountNotFoundException;
import co.com.pragma.accounts.model.accounts.account.Account;
import co.com.pragma.accounts.model.accounts.account.AccountId;
import co.com.pragma.accounts.ports.accounts.IAccountRepository;
import co.com.pragma.accounts.ports.accounts.IDomainEventPublisher;
import lombok.RequiredArgsConstructor;

/**
 * Elimina una cuenta. Verifica existencia primero para responder 404 (negocio)
 * en lugar de un borrado silencioso de un id inexistente, y publica
 * AccountDeleted despues de borrar.
 */
@RequiredArgsConstructor
public class DeleteAccountUseCase {

    private final IAccountRepository accountRepository;
    private final IDomainEventPublisher eventPublisher;

    public void execute(String id) {
        Account account = accountRepository.findById(AccountId.of(id))
            .orElseThrow(() -> new AccountNotFoundException(id));
        account.delete();
        accountRepository.deleteById(account.getId());
        eventPublisher.publishAll(account.pullEvents());
    }
}
