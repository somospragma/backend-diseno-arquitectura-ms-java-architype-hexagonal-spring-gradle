package co.com.pragma.accounts.model.accounts.account.event;

import co.com.pragma.accounts.model.shared.DomainEvent;
import java.time.Instant;
import java.util.UUID;

/** Evento de dominio: Se abrio una cuenta. Su type estable es ACCOUNT_CREATED. */
public record AccountOpened(String eventId, Instant occurredAt, String aggregateId) implements DomainEvent {

    /** Codigo estable del evento (contrato de mensajeria existente). */
    public static final String TYPE = "ACCOUNT_CREATED";

    /** Crea el evento con id nuevo y la hora actual. */
    public static AccountOpened of(String aggregateId) {
        return new AccountOpened(UUID.randomUUID().toString(), Instant.now(), aggregateId);
    }

    @Override
    public String type() {
        return TYPE;
    }

    @Override
    public int schemaVersion() {
        return 1;
    }
}
