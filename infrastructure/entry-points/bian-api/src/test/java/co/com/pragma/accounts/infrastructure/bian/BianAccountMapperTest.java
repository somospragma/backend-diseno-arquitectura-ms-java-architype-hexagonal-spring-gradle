package co.com.pragma.accounts.infrastructure.bian;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import co.com.pragma.accounts.model.accounts.AccountCommand;
import co.com.pragma.accounts.model.accounts.AccountPatchCommand;
import co.com.pragma.accounts.model.accounts.account.Account;
import co.com.pragma.accounts.model.accounts.account.AccountId;
import co.com.pragma.accounts.model.accounts.account.AccountStatus;
import co.com.pragma.accounts.model.accounts.account.EmailAddress;
import co.com.pragma.accounts.model.accounts.account.Money;
import co.com.pragma.accounts.model.exception.BusinessException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class BianAccountMapperTest {

    private final BianAccountMapper mapper = new BianAccountMapperImpl();

    private Account account(EmailAddress email, AccountStatus status) {
        return Account.restore(AccountId.of("acc-1"), "Jane Doe", email, "StandardCurrentAccount",
            Money.of(BigDecimal.TEN), status, LocalDateTime.now());
    }

    @Test
    void shouldMapAccountToBianResponseMaskingEmail() {
        RetrieveCurrentAccountFacilityResponse response =
            mapper.toResponse(account(EmailAddress.of("jane@example.com"), AccountStatus.ACTIVE));

        assertEquals("acc-1", response.currentAccountNumber().account());
        assertEquals("Jane Doe", response.currentAccountNumber().name());
        assertEquals("****@example.com", response.customerReference().itemInventoryType());
        assertEquals("StandardCurrentAccount", response.accountType().currentaccounttypevalues());
        assertEquals("Enabled", response.accountStatus().accountstatustypevalues());
    }

    @Test
    void shouldTolerateMissingEmailAndStatus() {
        RetrieveCurrentAccountFacilityResponse response = mapper.toResponse(account(null, null));

        assertNull(response.customerReference());
        assertNull(response.accountStatus());
    }

    @Test
    void shouldReturnNullForNullAccount() {
        assertNull(mapper.toResponse(null));
    }

    @Test
    void shouldMapInitiateToCommandWithZeroBalance() {
        AccountCommand command = mapper.toCommand(new InitiateCurrentAccountFacilityRequest(
            new AccountIdentificationDto(null, "Jane"),
            new CustomerReferenceDto("jane@example.com"),
            new AccountTypeDto("PersonalCurrentAccount")));

        assertEquals(new AccountCommand("Jane", "jane@example.com", "PersonalCurrentAccount", BigDecimal.ZERO), command);
    }

    @Test
    void shouldMapUpdateToPartialCommand() {
        AccountPatchCommand full = mapper.toUpdateCommand(new UpdateCurrentAccountFacilityRequest(
            new AccountIdentificationDto(null, "New"),
            new CustomerReferenceDto("new@example.com"),
            new AccountTypeDto("SalaryAccount")));
        AccountPatchCommand empty = mapper.toUpdateCommand(new UpdateCurrentAccountFacilityRequest(null, null, null));

        assertEquals(new AccountPatchCommand("New", "new@example.com", "SalaryAccount", null, null), full);
        assertEquals(new AccountPatchCommand(null, null, null, null, null), empty);
    }

    @Test
    void shouldMapControlToStatusOnlyCommand() {
        AccountPatchCommand command = mapper.toControlCommand(
            new ControlCurrentAccountFacilityRequest(new AccountStatusDto("Disabled")));

        assertEquals(new AccountPatchCommand(null, null, null, null, "INACTIVE"), command);
        assertThrows(BusinessException.class, () -> mapper.toControlCommand(
            new ControlCurrentAccountFacilityRequest(new AccountStatusDto("Proforma"))));
    }
}
