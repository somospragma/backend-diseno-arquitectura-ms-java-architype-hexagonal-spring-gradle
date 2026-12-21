package co.com.pragma.accounts.model.accounts.account;

import co.com.pragma.accounts.model.shared.DomainValidation;

/** Estado de la cuenta. Una cuenta nueva siempre inicia ACTIVE. */
public enum AccountStatus {
    ACTIVE,
    INACTIVE,
    FROZEN,
    BLOCKED,
    CLOSED;

    /** Convierte el texto del contrato HTTP (sensible a mayusculas) o falla con error de validacion. */
    public static AccountStatus parse(String value) {
        DomainValidation.requireNonBlank(value, "status");
        for (AccountStatus candidate : values()) {
            if (candidate.name().equals(value)) {
                return candidate;
            }
        }
        throw DomainValidation.invalid("status", "Unknown account status: " + value);
    }
}
