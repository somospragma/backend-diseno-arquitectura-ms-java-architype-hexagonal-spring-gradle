package co.com.pragma.accounts.ports.accounts;

import co.com.pragma.accounts.model.accounts.AccountEvent;

/** Puerto de salida para publicar eventos de dominio (SQS). Version imperativa. */
public interface IEventPublisher {
    void publish(AccountEvent event);
}
