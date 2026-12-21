package co.com.pragma.accounts.infrastructure.iso20022;

import co.com.pragma.accounts.model.accounts.BalanceStatement;
import co.com.pragma.accounts.model.shared.CurrencyCode;
import co.com.pragma.accounts.model.shared.Iban;
import co.com.pragma.accounts.model.shared.MonetaryAmount;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Combinators;
import net.jqwik.time.api.Dates;

/**
 * Generadores de dominio validos para las propiedades del perfil (PBT-07): IBAN con digitos de
 * control (mod 97), monedas ISO 4217 e importes con la escala de la moneda, acotados a 12 digitos
 * enteros para respetar totalDigits=18 / fractionDigits=5 del XSD. Las versiones de camt.053
 * se generan para que cada propiedad cubra v13 y v08.
 */
final class Iso20022Generators {

    private Iso20022Generators() {
    }

    static Arbitrary<Camt053Version> versions() {
        return Arbitraries.of(Camt053Version.values());
    }

    static Arbitrary<Iban> ibans() {
        Arbitrary<String> country = Arbitraries.strings().withCharRange('A', 'Z').ofLength(2);
        Arbitrary<String> bban = Arbitraries.strings()
            .withCharRange('0', '9').withCharRange('A', 'Z').ofMinLength(11).ofMaxLength(30);
        return Combinators.combine(country, bban).as(Iban::fromBban);
    }

    static Arbitrary<MonetaryAmount> amounts() {
        List<String> codes = new ArrayList<>(CurrencyCode.supportedCodes());
        Collections.sort(codes);
        return Arbitraries.of(codes).flatMap(code -> {
            int scale = CurrencyCode.of(code).minorUnits();
            return Arbitraries.longs().between(0L, 1_000_000_000_000L)
                .map(units -> MonetaryAmount.of(BigDecimal.valueOf(units, scale), code));
        });
    }

    static Arbitrary<LocalDate> dates() {
        return Dates.dates().between(LocalDate.of(2000, 1, 1), LocalDate.of(2100, 12, 31));
    }

    static Arbitrary<BalanceStatement> statements() {
        return Combinators.combine(ibans(), amounts(), dates()).as(BalanceStatement::new);
    }
}
