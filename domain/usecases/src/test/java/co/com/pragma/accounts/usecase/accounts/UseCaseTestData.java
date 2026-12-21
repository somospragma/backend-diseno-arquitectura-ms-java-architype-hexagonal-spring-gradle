package co.com.pragma.accounts.usecase.accounts;

import co.com.pragma.accounts.model.accounts.account.Account;
import co.com.pragma.accounts.model.accounts.account.AccountId;
import co.com.pragma.accounts.model.accounts.account.AccountStatus;
import co.com.pragma.accounts.model.accounts.account.EmailAddress;
import co.com.pragma.accounts.model.accounts.account.Money;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Datos de prueba compartidos por los tests de casos de uso. */
final class UseCaseTestData {

    static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 1, 15, 10, 30);

    private UseCaseTestData() {
    }

    static Account existing(String id) {
        return Account.restore(AccountId.of(id), "Old Name", EmailAddress.of("old@example.com"),
            "SAVINGS", Money.of(BigDecimal.TEN), AccountStatus.ACTIVE, CREATED_AT);
    }
}
