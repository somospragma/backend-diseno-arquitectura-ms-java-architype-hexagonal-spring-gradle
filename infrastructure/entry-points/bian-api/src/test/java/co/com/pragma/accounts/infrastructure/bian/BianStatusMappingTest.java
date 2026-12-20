package co.com.pragma.accounts.infrastructure.bian;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import co.com.pragma.accounts.model.accounts.account.AccountStatus;
import co.com.pragma.accounts.model.exception.BusinessException;
import org.junit.jupiter.api.Test;

class BianStatusMappingTest {

    @Test
    void shouldMapBianStatusesToDomain() {
        assertEquals(AccountStatus.ACTIVE, BianStatusMapping.toDomain("Enabled"));
        assertEquals(AccountStatus.INACTIVE, BianStatusMapping.toDomain("Disabled"));
        assertEquals(AccountStatus.FROZEN, BianStatusMapping.toDomain("Pending"));
        assertEquals(AccountStatus.CLOSED, BianStatusMapping.toDomain("Deleted"));
    }

    @Test
    void shouldRejectProformaUnknownAndNull() {
        assertThrows(BusinessException.class, () -> BianStatusMapping.toDomain("Proforma"));
        assertThrows(BusinessException.class, () -> BianStatusMapping.toDomain("whatever"));
        assertThrows(BusinessException.class, () -> BianStatusMapping.toDomain(null));
    }

    @Test
    void shouldMapDomainStatusesToBian() {
        assertEquals("Enabled", BianStatusMapping.toBian(AccountStatus.ACTIVE));
        assertEquals("Disabled", BianStatusMapping.toBian(AccountStatus.INACTIVE));
        assertEquals("Disabled", BianStatusMapping.toBian(AccountStatus.BLOCKED));
        assertEquals("Pending", BianStatusMapping.toBian(AccountStatus.FROZEN));
        assertEquals("Deleted", BianStatusMapping.toBian(AccountStatus.CLOSED));
    }
}
