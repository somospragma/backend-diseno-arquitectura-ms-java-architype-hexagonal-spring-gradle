package co.com.pragma.accounts.infrastructure.publisher;

import co.com.pragma.accounts.model.accounts.AccountEvent;
import co.com.pragma.accounts.model.shared.DomainEvent;
import co.com.pragma.accounts.ports.accounts.IDomainEventPublisher;
import co.com.pragma.accounts.ports.accounts.IEventPublisher;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * Entrega los eventos de dominio de un agregado al broker. Traduce cada evento
 * de dominio al mensaje de integracion existente ({@link AccountEvent}: mismos
 * campos accountId/eventId/type/occurredAt, por lo que el contrato de mensajes
 * no cambia) y lo publica con {@link IEventPublisher} (SQS) cuando esta
 * habilitado (sqs.enabled=true); si no hay publicador activo, solo registra
 * el evento en el log (nivel DEBUG).
 *
 * <p>Brecha conocida (MSG-BP-005): la publicacion ocurre despues de guardar pero
 * no en la misma transaccion (no hay outbox en este arquetipo). Un fallo del
 * broker tras guardar propaga TechnicalException sin revertir el cambio.
 */
@Component
public class DomainEventPublisherAdapter implements IDomainEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(DomainEventPublisherAdapter.class);

    private final ObjectProvider<IEventPublisher> eventPublisher;

    public DomainEventPublisherAdapter(ObjectProvider<IEventPublisher> eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @Override
    public void publishAll(List<DomainEvent> events) {
        IEventPublisher publisher = eventPublisher.getIfAvailable();
        for (DomainEvent event : events) {
            if (publisher == null) {
                log.debug("Domain event {} ({}) not published: no broker publisher enabled",
                    event.eventId(), event.type());
            } else {
                publisher.publish(toMessage(event));
            }
        }
    }

    static AccountEvent toMessage(DomainEvent event) {
        return new AccountEvent(event.aggregateId(), event.eventId(), event.type(), event.occurredAt());
    }
}
