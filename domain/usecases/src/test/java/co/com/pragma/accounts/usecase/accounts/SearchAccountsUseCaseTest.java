package co.com.pragma.accounts.usecase.accounts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import co.com.pragma.accounts.model.accounts.AccountSearchCriteria;
import co.com.pragma.accounts.model.accounts.account.Account;
import co.com.pragma.accounts.ports.accounts.IAccountRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SearchAccountsUseCaseTest {

    @Mock
    private IAccountRepository accountRepository;

    @InjectMocks
    private SearchAccountsUseCase useCase;

    @Test
    void shouldDelegateCriteriaAndLimitToRepository() {
        AccountSearchCriteria criteria = new AccountSearchCriteria("ACTIVE", null, null);
        when(accountRepository.search(criteria, 20)).thenReturn(List.of(UseCaseTestData.existing("acc-1")));

        List<Account> result = useCase.execute(criteria, 20);

        assertEquals(1, result.size());
        assertEquals("acc-1", result.get(0).getId().value());
    }
}
