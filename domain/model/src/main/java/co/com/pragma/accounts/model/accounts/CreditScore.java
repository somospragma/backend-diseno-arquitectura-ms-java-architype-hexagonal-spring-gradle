package co.com.pragma.accounts.model.accounts;

/**
 * Resultado de una consulta a un servicio externo de score crediticio.
 * Modelo de dominio: no expone tipos de transporte del adapter. Referencia la
 * cuenta por id (no por agregado).
 */
public record CreditScore(String accountId, int score, String band) {
}
