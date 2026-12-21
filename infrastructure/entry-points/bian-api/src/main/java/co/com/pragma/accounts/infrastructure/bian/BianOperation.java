package co.com.pragma.accounts.infrastructure.bian;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declara el operationId oficial BIAN (contracts/bian/CurrentAccount.yaml) que
 * implementa un handler. El test de contrato lo usa para verificar que cada ruta
 * expuesta existe en el YAML oficial.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface BianOperation {

    /** operationId oficial, p.ej. CurrentAccountFacility/Initiate. */
    String value();
}
