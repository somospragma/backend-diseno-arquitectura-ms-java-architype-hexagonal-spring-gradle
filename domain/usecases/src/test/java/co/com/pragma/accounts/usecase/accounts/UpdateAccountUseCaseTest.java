package co.com.pragma.accounts.usecase.accounts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import co.com.pragma.accounts.model.accounts.AccountCommand;
import co.com.pragma.accounts.model.accounts.AccountNotFoundException;
import co.com.pragma.accounts.model.accounts.account.Account;
import co.com.pragma.accounts.model.accounts.account.AccountId;
import co.com.pragma.accounts.model.accounts.account.AccountStatus;
import co.com.pragma.accounts.model.exception.BusinessException;
import co.com.pragma.accounts.model.shared.DomainEvent;
import co.com.pragma.accounts.ports.accounts.IAccountRepository;
import co.com.pragma.accounts.ports.accounts.IDomainEventPublisher;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UpdateAccountUseCaseTest {

    @Mock
    private IAccountRepository accountRepository;

    @Mock
    private IDomainEventPublisher eventPublisher;

    @InjectMocks
    private UpdateAccountUseCase useCase;

    @Test
    void shouldReplacePreservingIdStatusAndCreatedAtAndPublishUpdated() {
        when(accountRepository.findById(AccountId.of("acc-1")))
            .thenReturn(Optional.of(UseCaseTestData.existing("acc-1")));
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        Account result = useCase.execute("acc-1",
            new AccountCommand("New", "new@example.com", "CHECKING", new BigDecimal("3.5")));

        assertEquals("acc-1", result.getId().value());
        assertEquals(UseCaseTestData.CREATED_AT, result.getCreatedAt());
        assertEquals(AccountStatus.ACTIVE, result.getStatus());
        assertEquals("New", result.getHolderName());
        assertEquals("CHECKING", result.getAccountType());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<DomainEvent>> events = ArgumentCaptor.forClass(List.class);
        verify(eventPublisher).publishAll(events.capture());
        assertEquals("ACCOUNT_UPDATED", events.getValue().get(0).type());
    }

    @Test
    void shouldRejectInvalidReplacementWithoutSaving() {
        when(accountRepository.findById(AccountId.of("acc-1")))
            .thenReturn(Optional.of(UseCaseTestData.existing("acc-1")));

        assertThrows(BusinessException.class, () -> useCase.execute("acc-1",
            new AccountCommand("", "new@example.com", "CHECKING", BigDecimal.ONE)));

        verify(accountRepository, never()).save(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void shouldThrowNotFoundWhenMissing() {
        when(accountRepository.findById(AccountId.of("missing"))).thenReturn(Optional.empty());

        assertThrows(AccountNotFoundException.class, () -> useCase.execute("missing",
            new AccountCommand("N", "n@example.com", "SAVINGS", BigDecimal.ONE)));
    }
}
