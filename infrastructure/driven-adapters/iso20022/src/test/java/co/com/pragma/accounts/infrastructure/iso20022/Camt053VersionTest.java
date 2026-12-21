package co.com.pragma.accounts.infrastructure.iso20022;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class Camt053VersionTest {

    @Test
    void v13ShouldBeTheDefault() {
        assertEquals(Camt053Version.V13, Camt053Version.DEFAULT);
    }

    @Test
    void shouldExposeNamespaceMessageIdAndXsdResourcePerVersion() {
        assertEquals("urn:iso:std:iso:20022:tech:xsd:camt.053.001.13", Camt053Version.V13.namespace());
        assertEquals("urn:iso:std:iso:20022:tech:xsd:camt.053.001.08", Camt053Version.V08.namespace());
        assertEquals("camt.053.001.13", Camt053Version.V13.messageId());
        assertEquals("camt.053.001.08", Camt053Version.V08.messageId());
        assertEquals("iso20022/xsd/camt.053.001.13.xsd", Camt053Version.V13.xsdResource());
        assertEquals("iso20022/xsd/camt.053.001.08.xsd", Camt053Version.V08.xsdResource());
    }

    @ParameterizedTest
    @ValueSource(strings = {"13", " 13 ", "013"})
    void shouldParseVersion13(String text) {
        assertEquals(Camt053Version.V13, Camt053Version.parse(text));
    }

    @ParameterizedTest
    @ValueSource(strings = {"8", "08", " 08 "})
    void shouldParseVersion08(String text) {
        assertEquals(Camt053Version.V08, Camt053Version.parse(text));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "9", "12", "14", "-13", "abc", "13.0", "V13", "camt.053.001.13"})
    void shouldRejectUnsupportedVersions(String text) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> Camt053Version.parse(text));
        assertEquals(true, error.getMessage().contains("iso20022.camt053.version"));
    }

    @Test
    void shouldRejectANullVersion() {
        assertThrows(IllegalArgumentException.class, () -> Camt053Version.parse(null));
    }
}
