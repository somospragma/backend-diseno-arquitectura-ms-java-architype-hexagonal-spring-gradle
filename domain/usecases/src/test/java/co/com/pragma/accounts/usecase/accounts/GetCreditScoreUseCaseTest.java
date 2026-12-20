package co.com.pragma.accounts.usecase.accounts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.com.pragma.accounts.model.accounts.AccountNotFoundException;
import co.com.pragma.accounts.model.accounts.CreditScore;
import co.com.pragma.accounts.model.accounts.account.AccountId;
import co.com.pragma.accounts.ports.accounts.IAccountRepository;
import co.com.pragma.accounts.ports.accounts.ICreditScoreGateway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GetCreditScoreUseCaseTest {

    @Mock
    private IAccountRepository accountRepository;

    @Mock
    private ICreditScoreGateway creditScoreGateway;

    @InjectMocks
    private GetCreditScoreUseCase useCase;

    @Test
    void shouldReturnScoreWhenAccountExists() {
        AccountId id = AccountId.of("acc-1");
        when(accountRepository.existsById(id)).thenReturn(true);
        when(creditScoreGateway.getScore(id)).thenReturn(new CreditScore("acc-1", 700, "GOOD"));

        CreditScore result = useCase.execute("acc-1");

        assertEquals(700, result.score());
        assertEquals("GOOD", result.band());
    }

    @Test
    void shouldThrowNotFoundAndSkipExternalCallWhenMissing() {
        when(accountRepository.existsById(AccountId.of("missing"))).thenReturn(false);

        assertThrows(AccountNotFoundException.class, () -> useCase.execute("missing"));

        verify(creditScoreGateway, never()).getScore(any());
    }
}
