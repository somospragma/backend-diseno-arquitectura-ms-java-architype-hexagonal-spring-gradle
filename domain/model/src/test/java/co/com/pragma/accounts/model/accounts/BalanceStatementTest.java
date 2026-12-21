package co.com.pragma.accounts.model.accounts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import co.com.pragma.accounts.model.exception.BusinessException;
import co.com.pragma.accounts.model.shared.Iban;
import co.com.pragma.accounts.model.shared.MonetaryAmount;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class BalanceStatementTest {

    private static final Iban IBAN = Iban.of("GB82WEST12345698765432");
    private static final MonetaryAmount AMOUNT = MonetaryAmount.of(new BigDecimal("10.50"), "GBP");
    private static final LocalDate DATE = LocalDate.of(2026, 1, 31);

    @Test
    void shouldHoldItsParts() {
        BalanceStatement statement = new BalanceStatement(IBAN, AMOUNT, DATE);
        assertEquals(IBAN, statement.account());
        assertEquals(AMOUNT, statement.balance());
        assertEquals(DATE, statement.date());
    }

    @Test
    void shouldRejectMissingParts() {
        assertThrows(BusinessException.class, () -> new BalanceStatement(null, AMOUNT, DATE));
        assertThrows(BusinessException.class, () -> new BalanceStatement(IBAN, null, DATE));
        assertThrows(BusinessException.class, () -> new BalanceStatement(IBAN, AMOUNT, null));
    }
}
