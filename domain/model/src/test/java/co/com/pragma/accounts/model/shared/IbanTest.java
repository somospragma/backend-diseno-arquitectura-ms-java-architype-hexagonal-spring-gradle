package co.com.pragma.accounts.model.shared;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import co.com.pragma.accounts.model.exception.BusinessException;
import org.junit.jupiter.api.Test;

class IbanTest {

    @Test
    void shouldNormalizeSpacesAndCase() {
        Iban iban = Iban.of("gb82 west 1234 5698 7654 32");
        assertEquals("GB82WEST12345698765432", iban.value());
        assertEquals("GB", iban.countryCode());
    }

    @Test
    void shouldAcceptKnownValidIbans() {
        assertEquals("DE89370400440532013000", Iban.of("DE89370400440532013000").value());
        assertEquals("ES9121000418450200051332", Iban.of("ES91 2100 0418 4502 0005 1332").value());
    }

    @Test
    void shouldFormatInGroupsOfFour() {
        assertEquals("GB82 WEST 1234 5698 7654 32", Iban.of("GB82WEST12345698765432").formatted());
    }

    @Test
    void shouldRejectWrongCheckDigits() {
        BusinessException ex = assertThrows(BusinessException.class, () -> Iban.of("GB83WEST12345698765432"));
        assertEquals("ACC-400-001", ex.code());
    }

    @Test
    void shouldRejectBadFormatAndLength() {
        assertThrows(BusinessException.class, () -> Iban.of(null));
        assertThrows(BusinessException.class, () -> Iban.of(""));
        assertThrows(BusinessException.class, () -> Iban.of("GB82WEST1234569"));
        assertThrows(BusinessException.class, () -> Iban.of("1282WEST12345698765432"));
        assertThrows(BusinessException.class, () -> Iban.of("GB82WEST1234569876543212345678901234567"));
        assertThrows(BusinessException.class, () -> Iban.of("GB82-WEST-12345698765432"));
    }

    @Test
    void shouldBuildFromBbanComputingCheckDigits() {
        assertEquals("GB82WEST12345698765432", Iban.fromBban("GB", "WEST12345698765432").value());
        assertEquals("DE89370400440532013000", Iban.fromBban("DE", "370400440532013000").value());
    }

    @Test
    void shouldPadSingleDigitCheckNumbers() {
        Iban iban = Iban.fromBban("NL", "ABNA0417164300");
        assertEquals("NL91ABNA0417164300", iban.value());
    }

    @Test
    void shouldRejectInvalidCountryOrBban() {
        assertThrows(BusinessException.class, () -> Iban.fromBban(null, "12345678901"));
        assertThrows(BusinessException.class, () -> Iban.fromBban("gb", "12345678901"));
        assertThrows(BusinessException.class, () -> Iban.fromBban("GB", null));
        assertThrows(BusinessException.class, () -> Iban.fromBban("GB", "123"));
    }
}
