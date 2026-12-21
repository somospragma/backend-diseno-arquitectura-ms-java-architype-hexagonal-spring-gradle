package co.com.pragma.accounts.model.shared;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import co.com.pragma.accounts.model.exception.BusinessException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class MonetaryAmountTest {

    @Test
    void shouldRespectScalePerCurrency() {
        assertEquals(new BigDecimal("10.25"), MonetaryAmount.of(new BigDecimal("10.25"), "USD").amount());
        assertEquals(new BigDecimal("1000"), MonetaryAmount.of(new BigDecimal("1000"), "JPY").amount());
        assertEquals(new BigDecimal("1.234"), MonetaryAmount.of(new BigDecimal("1.234"), "KWD").amount());
        assertEquals(new BigDecimal("100"), MonetaryAmount.of(new BigDecimal("100.00"), "JPY").amount().stripTrailingZeros().setScale(0));
    }

    @Test
    void shouldRejectExcessScale() {
        assertThrows(BusinessException.class, () -> MonetaryAmount.of(new BigDecimal("10.255"), "USD"));
        assertThrows(BusinessException.class, () -> MonetaryAmount.of(new BigDecimal("10.5"), "JPY"));
        assertThrows(BusinessException.class, () -> MonetaryAmount.of(new BigDecimal("1.2345"), "KWD"));
    }

    @Test
    void shouldRejectNegativeAndNull() {
        assertThrows(BusinessException.class, () -> MonetaryAmount.of(new BigDecimal("-0.01"), "USD"));
        assertThrows(BusinessException.class, () -> new MonetaryAmount(null, CurrencyCode.of("USD")));
        assertThrows(BusinessException.class, () -> new MonetaryAmount(BigDecimal.ONE, null));
    }

    @Test
    void shouldCompareByNumericValueAndCurrency() {
        MonetaryAmount a = MonetaryAmount.of(new BigDecimal("2.50"), "USD");
        MonetaryAmount b = MonetaryAmount.of(new BigDecimal("2.5"), "USD");
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, MonetaryAmount.of(new BigDecimal("2.5"), "EUR"));
        assertNotEquals(a, MonetaryAmount.of(new BigDecimal("2.6"), "USD"));
        Object otherType = "2.5 USD";
        assertNotEquals(a, otherType);
    }
}
