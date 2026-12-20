package co.com.pragma.accounts.usecase.accounts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import co.com.pragma.accounts.model.accounts.AccountNotFoundException;
import co.com.pragma.accounts.model.accounts.account.AccountId;
import co.com.pragma.accounts.model.shared.DomainEvent;
import co.com.pragma.accounts.ports.accounts.IAccountRepository;
import co.com.pragma.accounts.ports.accounts.IDomainEventPublisher;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DeleteAccountUseCaseTest {

    @Mock
    private IAccountRepository accountRepository;

    @Mock
    private IDomainEventPublisher eventPublisher;

    @InjectMocks
    private DeleteAccountUseCase useCase;

    @Test
    void shouldDeleteAndPublishDeletedEventWhenExists() {
        when(accountRepository.findById(AccountId.of("acc-1")))
            .thenReturn(Optional.of(UseCaseTestData.existing("acc-1")));

        useCase.execute("acc-1");

        InOrder order = Mockito.inOrder(accountRepository, eventPublisher);
        order.verify(accountRepository).deleteById(AccountId.of("acc-1"));
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<DomainEvent>> events = ArgumentCaptor.forClass(List.class);
        order.verify(eventPublisher).publishAll(events.capture());
        assertEquals("ACCOUNT_DELETED", events.getValue().get(0).type());
    }

    @Test
    void shouldThrowAndNotDeleteWhenMissing() {
        when(accountRepository.findById(AccountId.of("missing"))).thenReturn(Optional.empty());

        assertThrows(AccountNotFoundException.class, () -> useCase.execute("missing"));

        verify(accountRepository, never()).deleteById(AccountId.of("missing"));
        verifyNoInteractions(eventPublisher);
    }
}
