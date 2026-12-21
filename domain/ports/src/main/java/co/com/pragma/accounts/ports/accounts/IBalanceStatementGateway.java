package co.com.pragma.accounts.ports.accounts;

import co.com.pragma.accounts.model.accounts.BalanceStatement;

/**
 * Puerto de salida (perfil ISO 20022) para emitir el estado de saldo de una
 * cuenta como mensaje interbancario. Implementado por el adaptador iso20022
 * (capa anticorrupcion); el dominio no conoce el formato del mensaje.
 */
public interface IBalanceStatementGateway {

    /** Emite el estado y devuelve el documento serializado (camt.053.001.08). */
    String issue(BalanceStatement statement);
}
