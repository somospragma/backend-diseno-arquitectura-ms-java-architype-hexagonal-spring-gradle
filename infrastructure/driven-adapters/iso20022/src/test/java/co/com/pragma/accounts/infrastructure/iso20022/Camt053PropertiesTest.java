package co.com.pragma.accounts.infrastructure.iso20022;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.MapPropertySource;

/** {@code iso20022.camt053.version}: 13 por defecto, 08 soportada, cualquier otro valor impide el arranque. */
class Camt053PropertiesTest {

    @Configuration
    @EnableConfigurationProperties(Camt053Properties.class)
    static class PropertiesConfig {
    }

    private static AnnotationConfigApplicationContext start(String version) {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        if (version != null) {
            context.getEnvironment().getPropertySources()
                .addFirst(new MapPropertySource("test", Map.of("iso20022.camt053.version", version)));
        }
        context.register(PropertiesConfig.class);
        context.refresh();
        return context;
    }

    @Test
    void shouldDefaultToVersion13() {
        try (AnnotationConfigApplicationContext context = start(null)) {
            assertEquals(Camt053Version.V13, context.getBean(Camt053Properties.class).resolveVersion());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"13", "08", "8"})
    void shouldBindASupportedVersion(String text) {
        try (AnnotationConfigApplicationContext context = start(text)) {
            assertEquals(Camt053Version.parse(text), context.getBean(Camt053Properties.class).resolveVersion());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"9", "14", "abc"})
    void shouldFailAtStartupWithAnUnsupportedVersion(String text) {
        RuntimeException failure = assertThrows(RuntimeException.class, () -> start(text).close());
        assertTrue(chainMessages(failure).contains("iso20022.camt053.version"), chainMessages(failure));
    }

    @Test
    void setterShouldRejectAnUnsupportedVersionAndKeepTheDefault() {
        Camt053Properties properties = new Camt053Properties();
        assertThrows(IllegalArgumentException.class, () -> properties.setVersion("99"));
        assertEquals(Camt053Version.V13, properties.resolveVersion());
    }

    private static String chainMessages(Throwable error) {
        StringBuilder messages = new StringBuilder();
        for (Throwable current = error; current != null; current = current.getCause()) {
            messages.append(current.getMessage()).append(" | ");
        }
        return messages.toString();
    }
}
