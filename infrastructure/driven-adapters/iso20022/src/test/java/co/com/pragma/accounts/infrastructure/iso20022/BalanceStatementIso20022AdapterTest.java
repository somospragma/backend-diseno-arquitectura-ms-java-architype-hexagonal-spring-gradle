package co.com.pragma.accounts.infrastructure.iso20022;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.com.pragma.accounts.model.accounts.BalanceStatement;
import co.com.pragma.accounts.model.shared.Iban;
import co.com.pragma.accounts.model.shared.MonetaryAmount;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class BalanceStatementIso20022AdapterTest {

    private final Camt053XsdValidator validator = mock(Camt053XsdValidator.class);

    private BalanceStatement statement() {
        return new BalanceStatement(Iban.of("GB82WEST12345698765432"),
            MonetaryAmount.of(new BigDecimal("10.50"), "GBP"), LocalDate.of(2026, 1, 31));
    }

    @ParameterizedTest
    @EnumSource(Camt053Version.class)
    void issueShouldReturnCamt053WithoutValidatingWhenXsdIsAbsent(Camt053Version version) {
        when(validator.isAvailable()).thenReturn(false);
        String xml = new BalanceStatementIso20022Adapter(new BalanceStatementCamt053Codec(version), validator)
            .issue(statement());
        assertThat(xml).contains(version.namespace()).contains("GB82WEST12345698765432");
        verify(validator, never()).validate(anyString());
    }

    @ParameterizedTest
    @EnumSource(Camt053Version.class)
    void issueShouldValidateWhenXsdIsPresent(Camt053Version version) {
        when(validator.isAvailable()).thenReturn(true);
        String xml = new BalanceStatementIso20022Adapter(new BalanceStatementCamt053Codec(version), validator)
            .issue(statement());
        verify(validator).validate(xml);
    }

    @Test
    void issueShouldEmitV13AndValidateWithTheRealXsdByDefault() {
        Camt053Properties defaults = new Camt053Properties();
        BalanceStatementIso20022Adapter adapter = new BalanceStatementIso20022Adapter(
            new BalanceStatementCamt053Codec(defaults), new Camt053XsdValidator(defaults));
        assertThat(adapter.issue(statement())).contains(Camt053Version.V13.namespace());
    }
}
