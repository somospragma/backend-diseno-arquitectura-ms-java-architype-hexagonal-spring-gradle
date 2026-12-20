package co.com.pragma.accounts.model.accounts.account;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Fabricas de datos de prueba reutilizables (solo tests). */
public final class AccountTestFixtures {

    public static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 1, 15, 10, 30);

    private AccountTestFixtures() {
    }

    /** Cuenta ACTIVE rehidratada, sin eventos pendientes. */
    public static Account restored(String id) {
        return Account.restore(AccountId.of(id), "Jane Doe", EmailAddress.of("jane@example.com"),
            "SAVINGS", Money.of(BigDecimal.TEN), AccountStatus.ACTIVE, CREATED_AT);
    }

    /** Cuenta recien abierta, con el evento AccountOpened pendiente. */
    public static Account opened(String id) {
        return Account.open(AccountId.of(id), "Jane Doe", EmailAddress.of("jane@example.com"),
            "SAVINGS", Money.of(BigDecimal.TEN), CREATED_AT);
    }
}
