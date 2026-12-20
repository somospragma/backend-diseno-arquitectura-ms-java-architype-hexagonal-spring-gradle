package co.com.pragma.accounts.infrastructure.iso20022;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.com.pragma.accounts.model.accounts.BalanceStatement;
import co.com.pragma.accounts.model.exception.BusinessException;
import co.com.pragma.accounts.model.shared.Iban;
import co.com.pragma.accounts.model.shared.MonetaryAmount;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Tests por ejemplos (PBT-10) del codec en las dos versiones de camt.053. */
class BalanceStatementCamt053CodecTest {

    private BalanceStatement statement() {
        return new BalanceStatement(
            Iban.of("GB82WEST12345698765432"),
            MonetaryAmount.of(new BigDecimal("1234.56"), "GBP"),
            LocalDate.of(2026, 1, 31));
    }

    @Test
    void version13ShouldBeTheDefaultOfTheConfiguration() {
        assertThat(new BalanceStatementCamt053Codec(new Camt053Properties()).version()).isEqualTo(Camt053Version.V13);
    }

    @ParameterizedTest
    @EnumSource(Camt053Version.class)
    void toXmlShouldContainTheMinimumCamt053Fields(Camt053Version version) {
        BalanceStatementCamt053Codec codec = new BalanceStatementCamt053Codec(version);
        String xml = codec.toXml(statement());
        assertThat(xml).contains(version.namespace());
        assertThat(xml).contains("BkToCstmrStmt", "GrpHdr", "MsgId", "CreDtTm");
        assertThat(xml).contains("GB82WEST12345698765432");
        assertThat(xml).contains("CLBD");
        assertThat(xml).contains("Ccy=\"GBP\"").contains("1234.56");
        assertThat(xml).contains("CRDT");
        assertThat(xml).contains("2026-01-31");
    }

    @ParameterizedTest
    @EnumSource(Camt053Version.class)
    void toXmlShouldNotContainTheNamespaceOfTheOtherVersion(Camt053Version version) {
        String xml = new BalanceStatementCamt053Codec(version).toXml(statement());
        for (Camt053Version other : Camt053Version.values()) {
            if (other != version) {
                assertThat(xml).doesNotContain(other.namespace());
            }
        }
    }

    @ParameterizedTest
    @EnumSource(Camt053Version.class)
    void shouldRoundTripTheDomainStatement(Camt053Version version) {
        BalanceStatementCamt053Codec codec = new BalanceStatementCamt053Codec(version);
        BalanceStatement original = statement();
        assertThat(codec.fromXml(codec.toXml(original))).isEqualTo(original);
    }

    @ParameterizedTest
    @EnumSource(Camt053Version.class)
    void shouldRoundTripZeroDecimalCurrencies(Camt053Version version) {
        BalanceStatementCamt053Codec codec = new BalanceStatementCamt053Codec(version);
        BalanceStatement yen = new BalanceStatement(
            Iban.of("DE89370400440532013000"),
            MonetaryAmount.of(new BigDecimal("1500"), "JPY"),
            LocalDate.of(2026, 2, 1));
        assertThat(codec.fromXml(codec.toXml(yen))).isEqualTo(yen);
    }

    @ParameterizedTest
    @EnumSource(Camt053Version.class)
    void shouldGenerateIdsWithinMax35Text(Camt053Version version) {
        String xml = new BalanceStatementCamt053Codec(version).toXml(statement());
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("<(?:\\w+:)?MsgId>([^<]+)</(?:\\w+:)?MsgId>").matcher(xml);
        assertThat(matcher.find()).isTrue();
        assertThat(matcher.group(1).length()).isLessThanOrEqualTo(35);
    }

    @ParameterizedTest
    @EnumSource(Camt053Version.class)
    void fromXmlShouldRejectGarbage(Camt053Version version) {
        BalanceStatementCamt053Codec codec = new BalanceStatementCamt053Codec(version);
        assertThatThrownBy(() -> codec.fromXml("not xml at all")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> codec.fromXml("<a/>")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> codec.fromXml(" ")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> codec.fromXml(null)).isInstanceOf(BusinessException.class);
    }

    @ParameterizedTest
    @EnumSource(Camt053Version.class)
    void fromXmlShouldRejectDtdAndEntities(Camt053Version version) {
        String xml = "<!DOCTYPE x [<!ENTITY e SYSTEM \"file:///etc/passwd\">]><x>&e;</x>";
        assertThatThrownBy(() -> new BalanceStatementCamt053Codec(version).fromXml(xml))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("DTD");
    }

    @ParameterizedTest
    @EnumSource(Camt053Version.class)
    void fromXmlShouldRejectADocumentOfAnotherVersion(Camt053Version version) {
        Camt053Version other = version == Camt053Version.V13 ? Camt053Version.V08 : Camt053Version.V13;
        String otherXml = new BalanceStatementCamt053Codec(other).toXml(statement());
        assertThatThrownBy(() -> new BalanceStatementCamt053Codec(version).fromXml(otherXml))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining(version.messageId());
    }

    @ParameterizedTest
    @EnumSource(Camt053Version.class)
    void fromXmlShouldRejectStatementsWithoutClosingBalance(Camt053Version version) {
        BalanceStatementCamt053Codec codec = new BalanceStatementCamt053Codec(version);
        String xml = codec.toXml(statement()).replace("CLBD", "OPBD");
        assertThatThrownBy(() -> codec.fromXml(xml))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("CLBD");
    }
}
