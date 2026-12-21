package co.com.pragma.accounts.model.accounts;

import org.jspecify.annotations.Nullable;
import java.math.BigDecimal;

/**
 * Datos de una actualizacion parcial (PATCH). Un campo nulo o en blanco no se
 * modifica. Valores crudos del borde: el agregado los valida.
 */
public record AccountPatchCommand(
    @Nullable String holderName,
    @Nullable String email,
    @Nullable String accountType,
    @Nullable BigDecimal balance,
    @Nullable String status) {
}
