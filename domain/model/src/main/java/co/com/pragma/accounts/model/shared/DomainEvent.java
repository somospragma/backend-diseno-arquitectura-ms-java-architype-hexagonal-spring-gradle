package co.com.pragma.accounts.model.shared;

import java.time.Instant;

/**
 * Evento de dominio: hecho de negocio ya ocurrido dentro de un agregado.
 * El {@code type} es un codigo estable (contrato de mensajeria); el
 * {@code schemaVersion} permite evolucionar el payload sin romper consumidores.
 */
public interface DomainEvent {

    /** Identificador unico del evento (UUID). */
    String eventId();

    /** Instante en que ocurrio el hecho. */
    Instant occurredAt();

    /** Identificador del agregado que origino el evento. */
    String aggregateId();

    /** Codigo estable del tipo de evento (p.ej. ACCOUNT_CREATED). */
    String type();

    /** Version del esquema del evento. */
    int schemaVersion();
}
