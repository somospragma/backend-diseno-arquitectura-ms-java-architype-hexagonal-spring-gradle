package co.com.pragma.accounts.model.accounts.account;

import static co.com.pragma.accounts.model.accounts.account.AccountTestFixtures.CREATED_AT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.com.pragma.accounts.model.accounts.account.event.AccountDeleted;
import co.com.pragma.accounts.model.accounts.account.event.AccountOpened;
import co.com.pragma.accounts.model.accounts.account.event.AccountUpdated;
import co.com.pragma.accounts.model.exception.BusinessException;
import co.com.pragma.accounts.model.shared.DomainEvent;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class AccountTest {

    private static final EmailAddress EMAIL = EmailAddress.of("jane@example.com");

    @Test
    void openShouldCreateActiveAccountAndRegisterOpenedEvent() {
        Account account = AccountTestFixtures.opened("acc-1");

        assertEquals("acc-1", account.getId().value());
        assertEquals("Jane Doe", account.getHolderName());
        assertEquals(EMAIL, account.getEmail());
        assertEquals("SAVINGS", account.getAccountType());
        assertEquals(Money.of(BigDecimal.TEN), account.getBalance());
        assertEquals(AccountStatus.ACTIVE, account.getStatus());
        assertEquals(CREATED_AT, account.getCreatedAt());

        List<DomainEvent> events = account.pullEvents();
        assertEquals(1, events.size());
        AccountOpened opened = assertInstanceOf(AccountOpened.class, events.get(0));
        assertEquals("ACCOUNT_CREATED", opened.type());
        assertEquals("acc-1", opened.aggregateId());
        assertEquals(1, opened.schemaVersion());
        assertNotNull(opened.eventId());
        assertNotNull(opened.occurredAt());
        assertTrue(account.pullEvents().isEmpty());
    }

    @Test
    void openWithDefaultClockShouldSetCreatedAt() {
        Account account = Account.open(AccountId.of("acc-9"), "Ada", EMAIL, "CHECKING", Money.zero());
        assertNotNull(account.getCreatedAt());
        assertEquals(AccountStatus.ACTIVE, account.getStatus());
    }

    @Test
    void openShouldEnforceInvariants() {
        AccountId id = AccountId.of("acc-1");
        Money ten = Money.of(BigDecimal.TEN);
        assertThrows(BusinessException.class, () -> Account.open(id, " ", EMAIL, "SAVINGS", ten));
        assertThrows(BusinessException.class, () -> Account.open(id, null, EMAIL, "SAVINGS", ten));
        assertThrows(BusinessException.class, () -> Account.open(id, "Jane", null, "SAVINGS", ten));
        assertThrows(BusinessException.class, () -> Account.open(id, "Jane", EMAIL, "", ten));
        assertThrows(BusinessException.class, () -> Account.open(id, "Jane", EMAIL, "SAVINGS", null));
    }

    @Test
    void restoreShouldNotRegisterEventsAndToleratePartialSnapshots() {
        Account account = Account.restore(AccountId.of("acc-2"), "Ada", null, "SAVINGS", null, null, null);
        assertTrue(account.pullEvents().isEmpty());
        assertNull(account.getEmail());
        assertNull(account.getBalance());
        assertNull(account.getStatus());
        assertNull(account.getCreatedAt());
    }

    @Test
    void replaceShouldChangeDataKeepIdentityStatusAndRegisterUpdated() {
        Account account = AccountTestFixtures.restored("acc-1");

        account.replace("New Name", EmailAddress.of("new@example.com"), "CHECKING", Money.of(new BigDecimal("5.50")));

        assertEquals("acc-1", account.getId().value());
        assertEquals("New Name", account.getHolderName());
        assertEquals("new@example.com", account.getEmail().value());
        assertEquals("CHECKING", account.getAccountType());
        assertEquals(Money.of(new BigDecimal("5.5")), account.getBalance());
        assertEquals(AccountStatus.ACTIVE, account.getStatus());
        assertEquals(CREATED_AT, account.getCreatedAt());
        List<DomainEvent> events = account.pullEvents();
        assertEquals(1, events.size());
        AccountUpdated updated = assertInstanceOf(AccountUpdated.class, events.get(0));
        assertEquals("ACCOUNT_UPDATED", updated.type());
        assertEquals(1, updated.schemaVersion());
        assertEquals("acc-1", updated.aggregateId());
    }

    @Test
    void replaceShouldEnforceInvariantsWithoutRegisteringEvents() {
        Account account = AccountTestFixtures.restored("acc-1");
        assertThrows(BusinessException.class, () -> account.replace("", EMAIL, "SAVINGS", Money.zero()));
        assertThrows(BusinessException.class, () -> account.replace("N", null, "SAVINGS", Money.zero()));
        assertThrows(BusinessException.class, () -> account.replace("N", EMAIL, " ", Money.zero()));
        assertThrows(BusinessException.class, () -> account.replace("N", EMAIL, "SAVINGS", null));
        assertTrue(account.pullEvents().isEmpty());
    }

    @Test
    void applyPatchShouldChangeOnlyProvidedFields() {
        Account account = AccountTestFixtures.restored("acc-1");

        account.applyPatch(null, null, null, Money.of(BigDecimal.ONE), AccountStatus.FROZEN);

        assertEquals("Jane Doe", account.getHolderName());
        assertEquals(EMAIL, account.getEmail());
        assertEquals("SAVINGS", account.getAccountType());
        assertEquals(Money.of(BigDecimal.ONE), account.getBalance());
        assertEquals(AccountStatus.FROZEN, account.getStatus());
        assertEquals(1, account.pullEvents().size());
    }

    @Test
    void applyPatchShouldChangeEveryField() {
        Account account = AccountTestFixtures.restored("acc-1");
        EmailAddress other = EmailAddress.of("other@example.com");

        account.applyPatch("Other", other, "CHECKING", Money.zero(), AccountStatus.BLOCKED);

        assertEquals("Other", account.getHolderName());
        assertEquals(other, account.getEmail());
        assertEquals("CHECKING", account.getAccountType());
        assertEquals(Money.zero(), account.getBalance());
        assertEquals(AccountStatus.BLOCKED, account.getStatus());
    }

    @Test
    void applyPatchShouldRejectBlankTexts() {
        Account account = AccountTestFixtures.restored("acc-1");
        assertThrows(BusinessException.class, () -> account.applyPatch(" ", null, null, null, null));
        assertThrows(BusinessException.class, () -> account.applyPatch(null, null, "", null, null));
    }

    @Test
    void deleteShouldRegisterDeletedEvent() {
        Account account = AccountTestFixtures.restored("acc-1");

        account.delete();

        List<DomainEvent> events = account.pullEvents();
        assertEquals(1, events.size());
        AccountDeleted deleted = assertInstanceOf(AccountDeleted.class, events.get(0));
        assertEquals("ACCOUNT_DELETED", deleted.type());
        assertEquals(1, deleted.schemaVersion());
        assertEquals("acc-1", deleted.aggregateId());
    }

    @Test
    void accountsShouldBeEqualById() {
        assertEquals(AccountTestFixtures.restored("acc-1"), AccountTestFixtures.opened("acc-1"));
        assertNotEquals(AccountTestFixtures.restored("acc-1"), AccountTestFixtures.restored("acc-2"));
    }

    @Test
    void eventsShouldHaveUniqueIds() {
        Account account = AccountTestFixtures.opened("acc-1");
        account.delete();
        List<DomainEvent> events = account.pullEvents();
        assertNotEquals(events.get(0).eventId(), events.get(1).eventId());
    }
}
