package co.com.pragma.accounts.model.shared;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import co.com.pragma.accounts.model.exception.BusinessException;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Combinators;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

/** Propiedades FIN-O-009: IBAN generado valido pasa; alterar un digito lo invalida. */
class IbanPropertiesTest {

    @Provide
    Arbitrary<Iban> validIbans() {
        Arbitrary<String> country = Arbitraries.strings().withCharRange('A', 'Z').ofLength(2);
        Arbitrary<String> bban = Arbitraries.strings()
            .withCharRange('0', '9').withCharRange('A', 'Z').ofMinLength(11).ofMaxLength(30);
        return Combinators.combine(country, bban).as(Iban::fromBban);
    }

    @Property(tries = 200)
    void generatedIbansAreValidAndStable(@ForAll("validIbans") Iban iban) {
        assertEquals(iban, Iban.of(iban.formatted()));
        assertEquals(iban.value(), Iban.of(iban.value().toLowerCase()).value());
    }

    @Property(tries = 200)
    void alteringOneDigitInvalidatesTheIban(@ForAll("validIbans") Iban iban, @ForAll int seed) {
        String value = iban.value();
        int position = 2 + Math.floorMod(seed, value.length() - 2);
        char original = value.charAt(position);
        if (!Character.isDigit(original)) {
            position = 2; // los digitos de control siempre son numericos
            original = value.charAt(position);
        }
        char replacement = original == '9' ? '0' : (char) (original + 1);
        String altered = value.substring(0, position) + replacement + value.substring(position + 1);
        assertThrows(BusinessException.class, () -> Iban.of(altered));
    }
}
