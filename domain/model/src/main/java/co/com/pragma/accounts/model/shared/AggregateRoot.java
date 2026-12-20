package co.com.pragma.accounts.model.shared;

import java.util.ArrayList;
import java.util.List;

/**
 * Raiz de agregado: unico punto de entrada al agregado y duena de sus
 * invariantes. Acumula eventos de dominio que el caso de uso entrega al puerto
 * de publicacion despues de persistir.
 *
 * @param <ID> tipo del identificador de la raiz
 */
public abstract class AggregateRoot<ID> extends Entity<ID> {

    private final List<DomainEvent> domainEvents = new ArrayList<>();

    protected AggregateRoot(ID id) {
        super(id);
    }

    /** Registra un evento de dominio pendiente de publicar. */
    protected void registerEvent(DomainEvent event) {
        domainEvents.add(event);
    }

    /**
     * Devuelve una copia inmutable de los eventos pendientes y limpia la lista
     * (cada evento se entrega una sola vez).
     */
    public List<DomainEvent> pullEvents() {
        List<DomainEvent> pulled = List.copyOf(domainEvents);
        domainEvents.clear();
        return pulled;
    }
}
