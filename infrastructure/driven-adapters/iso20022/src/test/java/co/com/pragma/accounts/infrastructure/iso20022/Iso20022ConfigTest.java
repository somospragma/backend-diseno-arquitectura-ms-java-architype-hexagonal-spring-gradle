package co.com.pragma.accounts.infrastructure.iso20022;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.com.pragma.accounts.model.accounts.BalanceStatement;
import co.com.pragma.accounts.model.shared.Iban;
import co.com.pragma.accounts.model.shared.MonetaryAmount;
import co.com.pragma.accounts.ports.accounts.IBalanceStatementGateway;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;

/** Arranque del perfil: la version sale de iso20022.camt053.version y una invalida impide arrancar. */
class Iso20022ConfigTest {

    private static AnnotationConfigApplicationContext start(String version) {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        if (version != null) {
            context.getEnvironment().getPropertySources()
                .addFirst(new MapPropertySource("test", Map.of("iso20022.camt053.version", version)));
        }
        context.register(Iso20022Config.class, BalanceStatementCamt053Codec.class,
            Camt053XsdValidator.class, BalanceStatementIso20022Adapter.class);
        context.refresh();
        return context;
    }

    private static BalanceStatement statement() {
        return new BalanceStatement(Iban.of("GB82WEST12345698765432"),
            MonetaryAmount.of(new BigDecimal("10.50"), "GBP"), LocalDate.of(2026, 1, 31));
    }

    @Test
    void shouldEmitCamt053Version13ByDefault() {
        try (AnnotationConfigApplicationContext context = start(null)) {
            assertThat(context.getBean(IBalanceStatementGateway.class).issue(statement()))
                .contains(Camt053Version.V13.namespace());
        }
    }

    @Test
    void shouldEmitCamt053Version08WhenConfigured() {
        try (AnnotationConfigApplicationContext context = start("08")) {
            assertThat(context.getBean(Camt053XsdValidator.class).version()).isEqualTo(Camt053Version.V08);
            assertThat(context.getBean(IBalanceStatementGateway.class).issue(statement()))
                .contains(Camt053Version.V08.namespace());
        }
    }

    @Test
    void shouldNotStartWithAnUnsupportedVersion() {
        assertThatThrownBy(() -> start("12").close()).isInstanceOf(RuntimeException.class);
    }
}
