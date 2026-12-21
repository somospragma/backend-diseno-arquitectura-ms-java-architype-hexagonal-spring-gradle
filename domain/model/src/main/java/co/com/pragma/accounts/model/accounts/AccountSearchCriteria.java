package co.com.pragma.accounts.model.accounts;

/**
 * Criterios de busqueda de cuentas. Modelo de dominio usado por el metodo HTTP
 * QUERY (busqueda con body). Los campos nulos no filtran (busqueda por ejemplo).
 */
public record AccountSearchCriteria(String status, String accountType, String holderName) {
}
