package co.com.pragma.accounts.infrastructure.iso20022;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.com.pragma.accounts.model.accounts.BalanceStatement;
import java.util.EnumMap;
import java.util.Map;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

/**
 * Propiedades (FIN-O-009 / PBT-02, PBT-03) para camt.053.001.13 y camt.053.001.08:
 * fromXml(toXml(x)) == x y todo XML generado cumple el XSD oficial de su version.
 * jqwik hace shrinking y reporta la semilla ante un fallo.
 */
class Camt053RoundTripPropertiesTest {

    /** El XSD oficial se carga una sola vez por version (parsearlo en cada intento seria lento). */
    private static final Map<Camt053Version, Camt053XsdValidator> VALIDATORS = new EnumMap<>(Camt053Version.class);

    static {
        for (Camt053Version version : Camt053Version.values()) {
            VALIDATORS.put(version, new Camt053XsdValidator(version));
        }
    }

    @Provide
    Arbitrary<BalanceStatement> statements() {
        return Iso20022Generators.statements();
    }

    @Provide
    Arbitrary<Camt053Version> versions() {
        return Iso20022Generators.versions();
    }

    @Property(tries = 100)
    void camt053RoundTripPreservesTheStatement(
        @ForAll("versions") Camt053Version version, @ForAll("statements") BalanceStatement statement) {
        BalanceStatementCamt053Codec codec = new BalanceStatementCamt053Codec(version);
        assertEquals(statement, codec.fromXml(codec.toXml(statement)));
    }

    @Property(tries = 50)
    void generatedXmlAlwaysCarriesTheNamespaceAndComplyWithTheOfficialXsd(
        @ForAll("versions") Camt053Version version, @ForAll("statements") BalanceStatement statement) {
        BalanceStatementCamt053Codec codec = new BalanceStatementCamt053Codec(version);
        Camt053XsdValidator validator = VALIDATORS.get(version);
        String xml = codec.toXml(statement);
        assertTrue(xml.contains(version.namespace()));
        assertDoesNotThrow(() -> validator.validate(xml));
    }
}
