package co.com.pragma.accounts.usecase.accounts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import co.com.pragma.accounts.model.accounts.AccountNotFoundException;
import co.com.pragma.accounts.model.accounts.account.Account;
import co.com.pragma.accounts.model.accounts.account.AccountId;
import co.com.pragma.accounts.ports.accounts.IAccountRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GetAccountUseCaseTest {

    @Mock
    private IAccountRepository accountRepository;

    @InjectMocks
    private GetAccountUseCase useCase;

    @Test
    void shouldReturnAccountWhenFound() {
        when(accountRepository.findById(AccountId.of("acc-1")))
            .thenReturn(Optional.of(UseCaseTestData.existing("acc-1")));

        Account result = useCase.execute("acc-1");

        assertEquals("acc-1", result.getId().value());
    }

    @Test
    void shouldThrowNotFoundWhenMissing() {
        when(accountRepository.findById(AccountId.of("missing"))).thenReturn(Optional.empty());

        AccountNotFoundException ex =
            assertThrows(AccountNotFoundException.class, () -> useCase.execute("missing"));

        assertEquals("ACC-404-001", ex.code());
    }

    @Test
    void shouldDelegatePaginationToRepository() {
        when(accountRepository.findAll(1, 25)).thenReturn(List.of(UseCaseTestData.existing("acc-2")));

        List<Account> result = useCase.findAll(1, 25);

        assertEquals(1, result.size());
    }
}
