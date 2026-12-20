package co.com.pragma.accounts.infrastructure.iso20022;

import java.time.Clock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wiring del perfil ISO 20022. Inerte salvo {@code iso20022.enabled=true}. La version de
 * camt.053 sale de {@code iso20022.camt053.version} (13 por defecto, 08), validada al arranque
 * ({@link Camt053Properties}); el XSD de esa version se carga del classpath.
 */
@Configuration
@ConditionalOnProperty(prefix = "iso20022", name = "enabled", havingValue = "true")
@EnableConfigurationProperties(Camt053Properties.class)
public class Iso20022Config {

    @Bean
    public Camt053Mapper camt053Mapper(Camt053Properties properties) {
        return new Camt053Mapper(properties.resolveVersion());
    }

    @Bean
    public Iso20022XsdValidator iso20022XsdValidator(Camt053Properties properties) {
        return new Iso20022XsdValidator(properties.resolveVersion());
    }

    @Bean
    public Iso20022BalanceStatementAdapter iso20022BalanceStatementAdapter(
        Camt053Mapper mapper, Iso20022XsdValidator validator, Clock clock) {
        return new Iso20022BalanceStatementAdapter(
            mapper, validator, clock, Iso20022BalanceStatementAdapter::newIsoId);
    }
}
