package co.com.pragma.accounts.infrastructure.iso20022;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Wiring del perfil ISO 20022 (stack imperativo). Solo registra {@link Camt053Properties}: la version de
 * camt.053 sale de {@code iso20022.camt053.version} (13 por defecto, 08) y una version no soportada impide
 * el arranque. El codec, el validador XSD y el adaptador son {@code @Component} de este modulo.
 */
@Configuration
@EnableConfigurationProperties(Camt053Properties.class)
public class Iso20022Config {
}
