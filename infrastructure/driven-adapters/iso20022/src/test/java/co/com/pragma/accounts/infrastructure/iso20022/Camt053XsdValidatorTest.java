package co.com.pragma.accounts.infrastructure.iso20022;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.com.pragma.accounts.model.accounts.BalanceStatement;
import co.com.pragma.accounts.model.exception.TechnicalException;
import co.com.pragma.accounts.model.shared.Iban;
import co.com.pragma.accounts.model.shared.MonetaryAmount;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class Camt053XsdValidatorTest {

    private static final String MINI_XSD = """
        <?xml version="1.0" encoding="UTF-8"?>
        <xs:schema xmlns:xs="http://www.w3.org/2001/XMLSchema" elementFormDefault="qualified">
          <xs:element name="root"><xs:complexType><xs:sequence>
            <xs:element name="id" type="xs:string"/>
          </xs:sequence></xs:complexType></xs:element>
        </xs:schema>
        """;

    private static String validXml(Camt053Version version) {
        return new BalanceStatementCamt053Codec(version).toXml(new BalanceStatement(
            Iban.of("GB82WEST12345698765432"),
            MonetaryAmount.of(new BigDecimal("10.50"), "GBP"),
            LocalDate.of(2026, 1, 31)));
    }

    @Test
    void shouldReportUnavailableWhenThereIsNoXsd() {
        Camt053XsdValidator validator = new Camt053XsdValidator(Camt053Version.V13, null);
        assertThat(validator.isAvailable()).isFalse();
        assertThatThrownBy(() -> validator.validate("<root/>"))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("XSD oficial no presente");
    }

    @Test
    void shouldValidateAgainstAnyXsdFile(@TempDir Path dir) throws IOException {
        Path xsd = Files.writeString(dir.resolve("mini.xsd"), MINI_XSD);
        Camt053XsdValidator validator = new Camt053XsdValidator(Camt053Version.V13, xsd.toUri().toURL());
        assertThat(validator.isAvailable()).isTrue();
        validator.validate("<root><id>1</id></root>");
        assertThatThrownBy(() -> validator.validate("<root><other/></root>"))
            .isInstanceOf(TechnicalException.class);
    }

    @Test
    void shouldRejectAnInvalidXsdFile(@TempDir Path dir) throws IOException {
        Path broken = Files.writeString(dir.resolve("broken.xsd"),
            "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"><xs:oops/></xs:schema>");
        assertThatThrownBy(() -> new Camt053XsdValidator(Camt053Version.V13, broken.toUri().toURL()))
            .isInstanceOf(IllegalStateException.class);
    }

    @ParameterizedTest
    @EnumSource(Camt053Version.class)
    void shouldLoadTheBundledOfficialXsdOfEachVersion(Camt053Version version) {
        Camt053XsdValidator validator = new Camt053XsdValidator(version);
        assertThat(validator.isAvailable()).isTrue();
        assertThat(validator.version()).isEqualTo(version);
        validator.validate(validXml(version));
    }

    @ParameterizedTest
    @EnumSource(Camt053Version.class)
    void shouldRejectADocumentWithoutMsgId(Camt053Version version) {
        String xml = validXml(version).replaceAll("<(\\w+:)?MsgId>[^<]*</(\\w+:)?MsgId>", "");
        assertThat(xml).doesNotContain("MsgId");
        assertThatThrownBy(() -> new Camt053XsdValidator(version).validate(xml)).isInstanceOf(TechnicalException.class);
    }

    @ParameterizedTest
    @EnumSource(Camt053Version.class)
    void shouldRejectADocumentWithTheNamespaceOfAnotherVersion(Camt053Version version) {
        Camt053Version other = version == Camt053Version.V13 ? Camt053Version.V08 : Camt053Version.V13;
        String xml = validXml(other);
        assertThatThrownBy(() -> new Camt053XsdValidator(version).validate(xml)).isInstanceOf(TechnicalException.class);
    }

    @ParameterizedTest
    @EnumSource(Camt053Version.class)
    void shouldRejectAnInvalidCurrency(Camt053Version version) {
        String xml = validXml(version).replace("Ccy=\"GBP\"", "Ccy=\"gb1\"");
        assertThat(xml).contains("Ccy=\"gb1\"");
        assertThatThrownBy(() -> new Camt053XsdValidator(version).validate(xml)).isInstanceOf(TechnicalException.class);
    }

    @ParameterizedTest
    @EnumSource(Camt053Version.class)
    void shouldRejectADocumentWithoutBalance(Camt053Version version) {
        String xml = validXml(version).replaceAll("(?s)<(\\w+:)?Bal>.*</(\\w+:)?Bal>", "");
        assertThat(xml).doesNotContain("Bal>");
        assertThatThrownBy(() -> new Camt053XsdValidator(version).validate(xml)).isInstanceOf(TechnicalException.class);
    }
}
