package co.com.pragma.accounts.ports.accounts;

import co.com.pragma.accounts.model.accounts.AccountEvent;

/**
 * Puerto de salida para publicar notificaciones fan-out (SNS). Separa el
 * concepto de "notificar a multiples suscriptores" del de "encolar trabajo" (SQS).
 * Version imperativa.
 */
public interface INotificationPublisher {
    void notify(AccountEvent event);
}
