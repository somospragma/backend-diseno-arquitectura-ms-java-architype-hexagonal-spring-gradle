package co.com.pragma.accounts.infrastructure.publisher;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.com.pragma.accounts.model.accounts.AccountEvent;
import co.com.pragma.accounts.model.accounts.account.event.AccountDeleted;
import co.com.pragma.accounts.model.accounts.account.event.AccountOpened;
import co.com.pragma.accounts.model.shared.DomainEvent;
import co.com.pragma.accounts.ports.accounts.IEventPublisher;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;

class DomainEventPublisherAdapterTest {

    @SuppressWarnings("unchecked")
    private final ObjectProvider<IEventPublisher> provider = mock(ObjectProvider.class);

    private final IEventPublisher sqs = mock(IEventPublisher.class);

    @Test
    void shouldMapDomainEventsToExistingMessageContractAndPublishInOrder() {
        when(provider.getIfAvailable()).thenReturn(sqs);
        DomainEvent opened = AccountOpened.of("acc-1");
        DomainEvent deleted = AccountDeleted.of("acc-1");

        new DomainEventPublisherAdapter(provider).publishAll(List.of(opened, deleted));

        ArgumentCaptor<AccountEvent> captor = ArgumentCaptor.forClass(AccountEvent.class);
        verify(sqs, org.mockito.Mockito.times(2)).publish(captor.capture());
        AccountEvent first = captor.getAllValues().get(0);
        assertThat(first.accountId()).isEqualTo("acc-1");
        assertThat(first.eventId()).isEqualTo(opened.eventId());
        assertThat(first.type()).isEqualTo("ACCOUNT_CREATED");
        assertThat(first.occurredAt()).isEqualTo(opened.occurredAt());
        assertThat(captor.getAllValues().get(1).type()).isEqualTo("ACCOUNT_DELETED");
    }

    @Test
    void shouldOnlyLogWhenNoBrokerPublisherIsEnabled() {
        when(provider.getIfAvailable()).thenReturn(null);

        new DomainEventPublisherAdapter(provider).publishAll(List.of(AccountOpened.of("acc-1")));

        verify(sqs, never()).publish(any());
    }

    @Test
    void shouldDoNothingForEmptyList() {
        when(provider.getIfAvailable()).thenReturn(sqs);

        new DomainEventPublisherAdapter(provider).publishAll(List.of());

        verify(sqs, never()).publish(any());
    }
}
