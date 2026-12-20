package co.com.pragma.accounts.infrastructure.bian;

import co.com.pragma.accounts.model.accounts.account.AccountStatus;
import co.com.pragma.accounts.model.shared.DomainValidation;

/**
 * Traduccion entre Accountstatustypevalues de BIAN (Enabled, Disabled, Deleted,
 * Proforma, Pending) y el estado del dominio. La conversion no es biyectiva:
 * FROZEN y BLOCKED no tienen equivalente exacto (ver docs/bian.md).
 */
public final class BianStatusMapping {

    private BianStatusMapping() {
    }

    /** Estado BIAN -> dominio. Proforma y valores desconocidos se rechazan (400). */
    public static AccountStatus toDomain(String bianStatus) {
        if (bianStatus == null) {
            throw DomainValidation.invalid("AccountStatus", "AccountStatus is required");
        }
        return switch (bianStatus) {
            case "Enabled" -> AccountStatus.ACTIVE;
            case "Disabled" -> AccountStatus.INACTIVE;
            case "Pending" -> AccountStatus.FROZEN;
            case "Deleted" -> AccountStatus.CLOSED;
            default -> throw DomainValidation.invalid("AccountStatus",
                "Unsupported BIAN account status: " + bianStatus);
        };
    }

    /** Dominio -> estado BIAN. */
    public static String toBian(AccountStatus status) {
        return switch (status) {
            case ACTIVE -> "Enabled";
            case INACTIVE, BLOCKED -> "Disabled";
            case FROZEN -> "Pending";
            case CLOSED -> "Deleted";
        };
    }
}
