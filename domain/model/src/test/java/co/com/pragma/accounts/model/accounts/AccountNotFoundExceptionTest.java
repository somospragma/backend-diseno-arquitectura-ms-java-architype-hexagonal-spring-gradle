package co.com.pragma.accounts.model.accounts;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AccountNotFoundExceptionTest {

    @Test
    void shouldCarryCatalogCodeAndAccountId() {
        AccountNotFoundException ex = new AccountNotFoundException("acc-1");
        assertEquals("ACC-404-001", ex.code());
        assertEquals("Account not found: acc-1", ex.getMessage());
        assertEquals("acc-1", ex.metadata().get("accountId"));
    }
}
