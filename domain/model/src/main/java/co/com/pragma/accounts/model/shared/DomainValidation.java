package co.com.pragma.accounts.model.shared;

import co.com.pragma.accounts.model.exception.BusinessException;
import co.com.pragma.accounts.model.exception.ErrorCatalog;
import java.util.Map;

/**
 * Utilidades de validacion de invariantes. Toda violacion se reporta como
 * {@link BusinessException} con el codigo VALIDATION_ERROR del catalogo (400).
 */
public final class DomainValidation {

    private DomainValidation() {
    }

    /** Crea la excepcion de validacion para un campo. */
    public static BusinessException invalid(String field, String message) {
        return new BusinessException(
            ErrorCatalog.VALIDATION_ERROR.code(), message, Map.of("field", field));
    }

    /** Exige un texto no nulo ni en blanco y devuelve el valor tal cual. */
    public static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw invalid(field, field + " must not be blank");
        }
        return value;
    }
}
