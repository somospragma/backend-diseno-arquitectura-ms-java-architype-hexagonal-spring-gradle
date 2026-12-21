package co.com.pragma.accounts.model.shared;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.com.pragma.accounts.model.exception.BusinessException;
import org.junit.jupiter.api.Test;

class CurrencyCodeTest {

    @Test
    void shouldAcceptStandardCurrencies() {
        assertEquals("USD", CurrencyCode.of("USD").value());
        assertEquals("COP", CurrencyCode.of("COP").value());
        assertEquals("EUR", CurrencyCode.of("EUR").value());
    }

    @Test
    void shouldExposeMinorUnits() {
        assertEquals(2, CurrencyCode.of("USD").minorUnits());
        assertEquals(0, CurrencyCode.of("JPY").minorUnits());
        assertEquals(0, CurrencyCode.of("KRW").minorUnits());
        assertEquals(3, CurrencyCode.of("KWD").minorUnits());
        assertEquals(3, CurrencyCode.of("BHD").minorUnits());
    }

    @Test
    void shouldRejectInvalidCodes() {
        assertThrows(BusinessException.class, () -> CurrencyCode.of(null));
        assertThrows(BusinessException.class, () -> CurrencyCode.of("usd"));
        assertThrows(BusinessException.class, () -> CurrencyCode.of("US"));
        assertThrows(BusinessException.class, () -> CurrencyCode.of("USDD"));
        assertThrows(BusinessException.class, () -> CurrencyCode.of("ZZZ"));
        assertThrows(BusinessException.class, () -> CurrencyCode.of("XXX"));
    }

    @Test
    void shouldListSupportedCodes() {
        assertTrue(CurrencyCode.supportedCodes().contains("USD"));
        assertTrue(CurrencyCode.supportedCodes().stream().allMatch(code -> code.length() == 3));
    }
}
