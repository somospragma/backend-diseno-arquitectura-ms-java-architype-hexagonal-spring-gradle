package co.com.pragma.accounts.infrastructure.bian;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declara el schema oficial BIAN (components/schemas) que modela un DTO. El
 * test de contrato verifica que cada propiedad del DTO exista en ese schema.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface BianSchema {

    /** Nombre del schema oficial, p.ej. InitiateCurrentAccountFacility. */
    String value();
}
