package co.com.pragma.accounts.ports.accounts;

import co.com.pragma.accounts.model.accounts.AccountEvent;

/**
 * Puerto de salida para publicar eventos en un stream (Kafka). La clave de
 * particion preserva el orden por agregado (accountId). Version imperativa.
 */
public interface IEventStreamPublisher {
    void publish(AccountEvent event);
}
