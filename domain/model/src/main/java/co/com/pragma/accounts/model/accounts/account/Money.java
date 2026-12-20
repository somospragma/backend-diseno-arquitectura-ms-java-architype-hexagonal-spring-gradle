package co.com.pragma.accounts.model.accounts.account;

import co.com.pragma.accounts.model.shared.DomainValidation;
import co.com.pragma.accounts.model.shared.ValueObject;
import java.math.BigDecimal;

/**
 * Saldo de la cuenta (value object): no negativo y con maximo 2 decimales
 * (escala de la columna de persistencia). La igualdad es numerica: 10 == 10.00.
 */
public record Money(BigDecimal amount) implements ValueObject {

    /** Escala maxima del saldo. */
    public static final int MAX_SCALE = 2;

    public Money {
        if (amount == null) {
            throw DomainValidation.invalid("balance", "Balance must not be null");
        }
        if (amount.signum() < 0) {
            throw DomainValidation.invalid("balance", "Balance must not be negative");
        }
        if (amount.stripTrailingZeros().scale() > MAX_SCALE) {
            throw DomainValidation.invalid("balance", "Balance allows at most " + MAX_SCALE + " decimals");
        }
    }

    public static Money of(BigDecimal amount) {
        return new Money(amount);
    }

    public static Money zero() {
        return new Money(BigDecimal.ZERO);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Money that && amount.compareTo(that.amount) == 0;
    }

    @Override
    public int hashCode() {
        return amount.stripTrailingZeros().hashCode();
    }
}
