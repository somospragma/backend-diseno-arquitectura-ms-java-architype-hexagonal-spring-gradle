package co.com.pragma.accounts.model.accounts.account;

import co.com.pragma.accounts.model.shared.DomainValidation;
import co.com.pragma.accounts.model.shared.ValueObject;
import java.util.UUID;

/** Identificador de la cuenta (value object). Nunca nulo ni en blanco. */
public record AccountId(String value) implements ValueObject {

    public AccountId {
        DomainValidation.requireNonBlank(value, "accountId");
    }

    public static AccountId of(String value) {
        return new AccountId(value);
    }

    /** Genera un identificador nuevo (UUID). */
    public static AccountId generate() {
        return new AccountId(UUID.randomUUID().toString());
    }
}
