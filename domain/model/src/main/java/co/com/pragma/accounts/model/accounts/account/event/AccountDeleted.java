package co.com.pragma.accounts.model.accounts.account.event;

import co.com.pragma.accounts.model.shared.DomainEvent;
import java.time.Instant;
import java.util.UUID;

/** Evento de dominio: Se elimino una cuenta. Su type estable es ACCOUNT_DELETED. */
public record AccountDeleted(String eventId, Instant occurredAt, String aggregateId) implements DomainEvent {

    /** Codigo estable del evento (contrato de mensajeria existente). */
    public static final String TYPE = "ACCOUNT_DELETED";

    /** Crea el evento con id nuevo y la hora actual. */
    public static AccountDeleted of(String aggregateId) {
        return new AccountDeleted(UUID.randomUUID().toString(), Instant.now(), aggregateId);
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
