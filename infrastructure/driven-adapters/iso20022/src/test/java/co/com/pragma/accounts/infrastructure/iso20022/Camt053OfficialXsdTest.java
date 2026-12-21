package co.com.pragma.accounts.infrastructure.iso20022;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import co.com.pragma.accounts.model.accounts.BalanceStatement;
import co.com.pragma.accounts.model.shared.Iban;
import co.com.pragma.accounts.model.shared.MonetaryAmount;
import java.math.BigDecimal;
import java.net.URL;
import java.time.LocalDate;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * Validacion XSD (FIN-O-010) del XML generado contra el XSD OFICIAL de iso20022.org de cada
 * version (v13 y v08), tomado del classpath (copiado de contracts/iso20022 en el build). Solo se
 * omite si el recurso faltara en el classpath.
 */
class Camt053OfficialXsdTest {

    @ParameterizedTest
    @EnumSource(Camt053Version.class)
    void generatedCamt053ShouldComplyWithTheOfficialXsd(Camt053Version version) {
        URL xsd = Camt053XsdValidator.bundledResource(version);
        assumeTrue(xsd != null, "XSD oficial no presente: ver docs/profiles.md");
        Camt053XsdValidator validator = new Camt053XsdValidator(version, xsd);
        assertThat(validator.isAvailable()).isTrue();
        BalanceStatementCamt053Codec codec = new BalanceStatementCamt053Codec(version);
        String xml = codec.toXml(new BalanceStatement(
            Iban.of("GB82WEST12345698765432"),
            MonetaryAmount.of(new BigDecimal("10.50"), "GBP"),
            LocalDate.of(2026, 1, 31)));
        assertThat(xml).contains(version.namespace());
        validator.validate(xml);
    }
}
