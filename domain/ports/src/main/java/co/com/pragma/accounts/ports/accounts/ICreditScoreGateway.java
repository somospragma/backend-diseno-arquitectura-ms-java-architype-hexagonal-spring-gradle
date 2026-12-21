package co.com.pragma.accounts.ports.accounts;

import co.com.pragma.accounts.model.accounts.CreditScore;
import co.com.pragma.accounts.model.accounts.account.AccountId;

/**
 * Puerto de salida (driven) para consultar el score crediticio en un servicio
 * externo. Retorno plano (imperativo). El adapter aplica resiliencia
 * (timeout + retry + circuit breaker + bulkhead).
 */
public interface ICreditScoreGateway {

    CreditScore getScore(AccountId accountId);
}
