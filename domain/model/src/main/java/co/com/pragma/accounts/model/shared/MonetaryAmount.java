package co.com.pragma.accounts.model.shared;

import java.math.BigDecimal;

/**
 * Importe monetario: valor decimal no negativo + moneda ISO 4217. La escala
 * maxima es la de la unidad menor de la moneda (p.ej. 2 USD, 0 JPY, 3 KWD).
 * El signo contable (debito/credito) se modela aparte, no en el importe.
 */
public record MonetaryAmount(BigDecimal amount, CurrencyCode currency) implements ValueObject {

    public MonetaryAmount {
        if (amount == null) {
            throw DomainValidation.invalid("amount", "Amount must not be null");
        }
        if (currency == null) {
            throw DomainValidation.invalid("currency", "Currency must not be null");
        }
        if (amount.signum() < 0) {
            throw DomainValidation.invalid("amount", "Amount must not be negative");
        }
        if (amount.stripTrailingZeros().scale() > currency.minorUnits()) {
            throw DomainValidation.invalid("amount",
                "Amount scale exceeds " + currency.minorUnits() + " decimals for " + currency.value());
        }
    }

    public static MonetaryAmount of(BigDecimal amount, String currency) {
        return new MonetaryAmount(amount, CurrencyCode.of(currency));
    }

    /** Igualdad por valor numerico (2.50 equivale a 2.5) y moneda. */
    @Override
    public boolean equals(Object other) {
        return other instanceof MonetaryAmount that
            && amount.compareTo(that.amount) == 0
            && currency.equals(that.currency);
    }

    @Override
    public int hashCode() {
        return 31 * amount.stripTrailingZeros().hashCode() + currency.hashCode();
    }
}
