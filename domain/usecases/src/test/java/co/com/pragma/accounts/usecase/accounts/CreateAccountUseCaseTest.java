package co.com.pragma.accounts.usecase.accounts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import co.com.pragma.accounts.model.accounts.AccountCommand;
import co.com.pragma.accounts.model.accounts.account.Account;
import co.com.pragma.accounts.model.accounts.account.AccountStatus;
import co.com.pragma.accounts.model.exception.BusinessException;
import co.com.pragma.accounts.model.shared.DomainEvent;
import co.com.pragma.accounts.ports.accounts.IAccountRepository;
import co.com.pragma.accounts.ports.accounts.IDomainEventPublisher;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CreateAccountUseCaseTest {

    @Mock
    private IAccountRepository accountRepository;

    @Mock
    private IDomainEventPublisher eventPublisher;

    @InjectMocks
    private CreateAccountUseCase useCase;

    private AccountCommand command() {
        return new AccountCommand("Jane Doe", "jane@example.com", "SAVINGS", BigDecimal.ZERO);
    }

    @Test
    void shouldOpenActiveAccountSaveItAndPublishEventsAfterwards() {
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        Account result = useCase.execute(command());

        assertEquals(AccountStatus.ACTIVE, result.getStatus());
        assertNotNull(result.getId());
        assertNotNull(result.getCreatedAt());
        assertEquals("Jane Doe", result.getHolderName());

        InOrder order = Mockito.inOrder(accountRepository, eventPublisher);
        order.verify(accountRepository).save(any(Account.class));
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<DomainEvent>> events = ArgumentCaptor.forClass(List.class);
        order.verify(eventPublisher).publishAll(events.capture());
        assertEquals(1, events.getValue().size());
        assertEquals("ACCOUNT_CREATED", events.getValue().get(0).type());
        assertEquals(result.getId().value(), events.getValue().get(0).aggregateId());
    }

    @Test
    void shouldRejectInvalidDataWithoutSavingNorPublishing() {
        AccountCommand invalid = new AccountCommand("Jane", "not-an-email", "SAVINGS", BigDecimal.ZERO);

        assertThrows(BusinessException.class, () -> useCase.execute(invalid));

        verify(accountRepository, never()).save(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void shouldRejectMissingBalanceAndEmail() {
        assertThrows(BusinessException.class,
            () -> useCase.execute(new AccountCommand("Jane", "j@x.co", "SAVINGS", null)));
        assertThrows(BusinessException.class,
            () -> useCase.execute(new AccountCommand("Jane", null, "SAVINGS", BigDecimal.ONE)));
        assertThrows(BusinessException.class,
            () -> useCase.execute(new AccountCommand("Jane", "j@x.co", "SAVINGS", new BigDecimal("-1"))));
    }

    @Test
    void shouldNotPublishWhenSaveFails() {
        when(accountRepository.save(any(Account.class))).thenThrow(new IllegalStateException("db down"));

        assertThrows(IllegalStateException.class, () -> useCase.execute(command()));

        verifyNoInteractions(eventPublisher);
    }
}
