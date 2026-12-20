package co.com.pragma.accounts.model.shared;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import co.com.pragma.accounts.model.exception.BusinessException;
import org.junit.jupiter.api.Test;

class BicTest {

    @Test
    void shouldAcceptEightAndElevenCharacters() {
        assertEquals("DEUTDEFF", Bic.of("DEUTDEFF").value());
        assertEquals("DEUTDEFF500", Bic.of("DEUTDEFF500").value());
        assertEquals("BCOLCOBM", Bic.of("BCOLCOBM").value());
    }

    @Test
    void shouldRejectInvalidBic() {
        assertThrows(BusinessException.class, () -> Bic.of(null));
        assertThrows(BusinessException.class, () -> Bic.of("DEUTDEF"));
        assertThrows(BusinessException.class, () -> Bic.of("DEUTDEFF50"));
        assertThrows(BusinessException.class, () -> Bic.of("deutdeff"));
        assertThrows(BusinessException.class, () -> Bic.of("1EUTDEFF"));
        assertThrows(BusinessException.class, () -> Bic.of("DEUTDEFF5000"));
    }
}
