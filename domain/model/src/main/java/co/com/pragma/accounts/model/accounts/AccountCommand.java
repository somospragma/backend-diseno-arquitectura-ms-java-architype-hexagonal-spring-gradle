package co.com.pragma.accounts.model.accounts;

import java.math.BigDecimal;

/**
 * Datos de entrada para abrir (POST) o reemplazar (PUT) una cuenta. Valores
 * crudos del borde: el agregado los valida y los convierte en value objects.
 */
public record AccountCommand(String holderName, String email, String accountType, BigDecimal balance) {
}
