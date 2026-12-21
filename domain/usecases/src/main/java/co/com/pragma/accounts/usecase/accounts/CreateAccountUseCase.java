package co.com.pragma.accounts.usecase.accounts;

import co.com.pragma.accounts.model.accounts.AccountCommand;
import co.com.pragma.accounts.model.accounts.account.Account;
import co.com.pragma.accounts.model.accounts.account.AccountId;
import co.com.pragma.accounts.model.accounts.account.EmailAddress;
import co.com.pragma.accounts.model.accounts.account.Money;
import co.com.pragma.accounts.ports.accounts.IAccountRepository;
import co.com.pragma.accounts.ports.accounts.IDomainEventPublisher;
import lombok.RequiredArgsConstructor;

/**
 * Abre una cuenta (estado inicial ACTIVE). Orquesta: crea el agregado, lo guarda
 * y SOLO despues entrega sus eventos de dominio al publicador. Clase Java plana
 * (sin Spring): se auto-registra como bean via UseCasesConfig (regex ^.+UseCase$).
 */
@RequiredArgsConstructor
public class CreateAccountUseCase {

    private final IAccountRepository accountRepository;
    private final IDomainEventPublisher eventPublisher;

    public Account execute(AccountCommand command) {
        Account account = Account.open(
            AccountId.generate(),
            command.holderName(),
            EmailAddress.of(command.email()),
            command.accountType(),
            Money.of(command.balance()));
        Account saved = accountRepository.save(account);
        eventPublisher.publishAll(account.pullEvents());
        return saved;
    }
}
