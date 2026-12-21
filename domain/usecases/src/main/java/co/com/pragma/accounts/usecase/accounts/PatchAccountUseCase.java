package co.com.pragma.accounts.usecase.accounts;

import org.jspecify.annotations.Nullable;
import co.com.pragma.accounts.model.accounts.AccountNotFoundException;
import co.com.pragma.accounts.model.accounts.AccountPatchCommand;
import co.com.pragma.accounts.model.accounts.account.Account;
import co.com.pragma.accounts.model.accounts.account.AccountId;
import co.com.pragma.accounts.model.accounts.account.AccountStatus;
import co.com.pragma.accounts.model.accounts.account.EmailAddress;
import co.com.pragma.accounts.model.accounts.account.Money;
import co.com.pragma.accounts.ports.accounts.IAccountRepository;
import co.com.pragma.accounts.ports.accounts.IDomainEventPublisher;
import lombok.RequiredArgsConstructor;

/**
 * Actualizacion parcial de una cuenta (HTTP PATCH): solo aplica los campos
 * presentes (no nulos ni en blanco). Falla con 404 si no existe. Las reglas de
 * cada campo las valida el agregado.
 */
@RequiredArgsConstructor
public class PatchAccountUseCase {

    private final IAccountRepository accountRepository;
    private final IDomainEventPublisher eventPublisher;

    public Account execute(String id, AccountPatchCommand command) {
        Account account = accountRepository.findById(AccountId.of(id))
            .orElseThrow(() -> new AccountNotFoundException(id));
        account.applyPatch(
            presentOrNull(command.holderName()),
            isPresent(command.email()) ? EmailAddress.of(command.email()) : null,
            presentOrNull(command.accountType()),
            command.balance() == null ? null : Money.of(command.balance()),
            isPresent(command.status()) ? AccountStatus.parse(command.status()) : null);
        Account saved = accountRepository.save(account);
        eventPublisher.publishAll(account.pullEvents());
        return saved;
    }

    private static boolean isPresent(@Nullable String value) {
        return value != null && !value.isBlank();
    }

    private static @Nullable String presentOrNull(@Nullable String value) {
        return isPresent(value) ? value : null;
    }
}
