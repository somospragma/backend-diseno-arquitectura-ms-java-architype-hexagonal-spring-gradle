package co.com.pragma.accounts.model.accounts.account.event;

import co.com.pragma.accounts.model.shared.DomainEvent;
import java.time.Instant;
import java.util.UUID;

/** Evento de dominio: Se modifico una cuenta (reemplazo, parche o cambio de estado). Su type estable es ACCOUNT_UPDATED. */
public record AccountUpdated(String eventId, Instant occurredAt, String aggregateId) implements DomainEvent {

    /** Codigo estable del evento (contrato de mensajeria existente). */
    public static final String TYPE = "ACCOUNT_UPDATED";

    /** Crea el evento con id nuevo y la hora actual. */
    public static AccountUpdated of(String aggregateId) {
        return new AccountUpdated(UUID.randomUUID().toString(), Instant.now(), aggregateId);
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
