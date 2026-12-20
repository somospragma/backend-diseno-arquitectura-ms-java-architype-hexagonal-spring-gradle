package co.com.pragma.accounts.model.shared;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import co.com.pragma.accounts.model.exception.BusinessException;
import org.junit.jupiter.api.Test;

class DomainValidationTest {

    @Test
    void invalidShouldCarryCatalogCodeAndField() {
        BusinessException ex = DomainValidation.invalid("email", "bad email");
        assertEquals("ACC-400-001", ex.code());
        assertEquals("bad email", ex.getMessage());
        assertEquals("email", ex.metadata().get("field"));
    }

    @Test
    void requireNonBlankShouldReturnValueOrFail() {
        assertEquals("x", DomainValidation.requireNonBlank("x", "f"));
        assertThrows(BusinessException.class, () -> DomainValidation.requireNonBlank(null, "f"));
        assertThrows(BusinessException.class, () -> DomainValidation.requireNonBlank("  ", "f"));
    }
}
