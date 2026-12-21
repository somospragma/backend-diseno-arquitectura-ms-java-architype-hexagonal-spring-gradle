package co.com.pragma.accounts.ports.accounts;

import co.com.pragma.accounts.model.shared.DomainEvent;
import java.util.List;

/**
 * Puerto de salida para entregar los eventos de dominio de un agregado. El
 * caso de uso lo invoca SIEMPRE despues de persistir con exito. El mapeo del
 * evento de dominio al mensaje de integracion vive en infraestructura.
 */
public interface IDomainEventPublisher {

    void publishAll(List<DomainEvent> events);
}
