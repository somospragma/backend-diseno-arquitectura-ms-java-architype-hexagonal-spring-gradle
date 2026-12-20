package co.com.pragma.accounts.model.accounts;

import java.math.BigDecimal;

/**
 * Datos de una actualizacion parcial (PATCH). Un campo nulo o en blanco no se
 * modifica. Valores crudos del borde: el agregado los valida.
 */
public record AccountPatchCommand(
    String holderName, String email, String accountType, BigDecimal balance, String status) {
}
