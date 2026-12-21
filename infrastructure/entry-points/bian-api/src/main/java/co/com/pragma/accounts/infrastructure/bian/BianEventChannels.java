package co.com.pragma.accounts.infrastructure.bian;

import co.com.pragma.accounts.model.accounts.account.event.AccountOpened;
import co.com.pragma.accounts.model.accounts.account.event.AccountUpdated;
import co.com.pragma.accounts.model.shared.DomainEvent;
import java.util.Optional;

/**
 * Mapeo evento de dominio -> canal AsyncAPI oficial de BIAN
 * (contracts/bian/asyncapi/CurrentAccount.yaml). AccountDeleted no tiene canal
 * en el CR CurrentAccountFacility.
 */
public final class BianEventChannels {

    public static final String CREATED = "CurrentAccountFacility/Created";
    public static final String UPDATED = "CurrentAccountFacility/Updated";

    private BianEventChannels() {
    }

    public static Optional<String> channelFor(DomainEvent event) {
        return switch (event.type()) {
            case AccountOpened.TYPE -> Optional.of(CREATED);
            case AccountUpdated.TYPE -> Optional.of(UPDATED);
            default -> Optional.empty();
        };
    }
}
