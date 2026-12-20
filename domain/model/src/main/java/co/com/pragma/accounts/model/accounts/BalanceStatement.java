package co.com.pragma.accounts.model.accounts;

import co.com.pragma.accounts.model.shared.DomainValidation;
import co.com.pragma.accounts.model.shared.Iban;
import co.com.pragma.accounts.model.shared.MonetaryAmount;
import co.com.pragma.accounts.model.shared.ValueObject;
import java.time.LocalDate;

/**
 * Estado de saldo de una cuenta a una fecha (perfil ISO 20022: se emite como
 * camt.053). Value object del contexto Accounts.
 */
public record BalanceStatement(Iban account, MonetaryAmount balance, LocalDate date)
    implements ValueObject {

    public BalanceStatement {
        if (account == null) {
            throw DomainValidation.invalid("account", "account must not be null");
        }
        if (balance == null) {
            throw DomainValidation.invalid("balance", "balance must not be null");
        }
        if (date == null) {
            throw DomainValidation.invalid("date", "date must not be null");
        }
    }
}
