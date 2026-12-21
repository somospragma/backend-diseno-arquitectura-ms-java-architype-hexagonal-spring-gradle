package co.com.pragma.accounts.model.accounts.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import co.com.pragma.accounts.model.exception.BusinessException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class AccountValueObjectsTest {

    @Test
    void accountIdShouldRejectBlank() {
        assertEquals("acc-1", AccountId.of("acc-1").value());
        assertThrows(BusinessException.class, () -> AccountId.of(null));
        assertThrows(BusinessException.class, () -> AccountId.of(" "));
    }

    @Test
    void accountIdGenerateShouldBeUnique() {
        AccountId first = AccountId.generate();
        assertNotNull(first.value());
        assertNotEquals(first, AccountId.generate());
    }

    @Test
    void emailShouldValidateFormat() {
        assertEquals("a@b.co", EmailAddress.of("a@b.co").value());
        assertThrows(BusinessException.class, () -> EmailAddress.of(null));
        assertThrows(BusinessException.class, () -> EmailAddress.of(""));
        assertThrows(BusinessException.class, () -> EmailAddress.of("not-an-email"));
        assertThrows(BusinessException.class, () -> EmailAddress.of("a@@b.co"));
        assertThrows(BusinessException.class, () -> EmailAddress.of("a b@c.co"));
        assertThrows(BusinessException.class, () -> EmailAddress.of("a@" + "b".repeat(260)));
    }

    @Test
    void moneyShouldBeNonNegativeWithMaxTwoDecimals() {
        assertEquals(new BigDecimal("0"), Money.zero().amount());
        assertEquals(new BigDecimal("12.34"), Money.of(new BigDecimal("12.34")).amount());
        assertThrows(BusinessException.class, () -> Money.of(null));
        assertThrows(BusinessException.class, () -> Money.of(new BigDecimal("-0.01")));
        assertThrows(BusinessException.class, () -> Money.of(new BigDecimal("1.234")));
    }

    @Test
    void moneyShouldCompareNumerically() {
        assertEquals(Money.of(new BigDecimal("10")), Money.of(new BigDecimal("10.00")));
        assertEquals(Money.of(new BigDecimal("10")).hashCode(), Money.of(new BigDecimal("10.00")).hashCode());
        assertNotEquals(Money.of(BigDecimal.TEN), Money.of(BigDecimal.ONE));
        Object otherType = BigDecimal.TEN;
        assertNotEquals(Money.of(BigDecimal.TEN), otherType);
    }

    @Test
    void statusParseShouldAcceptKnownValuesOnly() {
        assertEquals(AccountStatus.ACTIVE, AccountStatus.parse("ACTIVE"));
        assertEquals(AccountStatus.FROZEN, AccountStatus.parse("FROZEN"));
        assertThrows(BusinessException.class, () -> AccountStatus.parse("active"));
        assertThrows(BusinessException.class, () -> AccountStatus.parse("NOPE"));
        assertThrows(BusinessException.class, () -> AccountStatus.parse(null));
    }
}
