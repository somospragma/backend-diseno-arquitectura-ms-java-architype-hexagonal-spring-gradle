package co.com.pragma.accounts.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import co.com.pragma.accounts.model.accounts.AccountSearchCriteria;
import co.com.pragma.accounts.model.accounts.account.Account;
import co.com.pragma.accounts.model.accounts.account.AccountId;
import co.com.pragma.accounts.model.accounts.account.AccountStatus;
import co.com.pragma.accounts.model.accounts.account.EmailAddress;
import co.com.pragma.accounts.model.accounts.account.Money;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

/**
 * Test de integracion del adapter JPA sobre H2 embebido (@DataJpaTest). Verifica
 * el mapeo dominio&lt;-&gt;entidad, la paginacion con tope y el borrado. No usa
 * Docker/Testcontainers (H2 en memoria).
 */
@DataJpaTest
@Import({AccountJpaAdapter.class, AccountEntityMapperImpl.class})
class AccountJpaAdapterTest {

    @Autowired
    private AccountJpaAdapter adapter;

    @Autowired
    private AccountEntityMapper mapper;

    private Account sample(String name) {
        return sample(name, AccountStatus.ACTIVE);
    }

    private Account sample(String name, AccountStatus status) {
        return Account.restore(AccountId.generate(), name, EmailAddress.of(name + "@example.com"),
            "SAVINGS", Money.of(BigDecimal.TEN), status, LocalDateTime.now());
    }

    @Test
    void shouldSaveAndFindByIdRoundTrippingTheAggregate() {
        Account saved = adapter.save(sample("Jane"));

        Optional<Account> found = adapter.findById(saved.getId());

        assertThat(found).isPresent();
        assertThat(found.get().getHolderName()).isEqualTo("Jane");
        assertThat(found.get().getEmail().value()).isEqualTo("Jane@example.com");
        assertThat(found.get().getBalance()).isEqualTo(Money.of(BigDecimal.TEN));
        assertThat(found.get().getStatus()).isEqualTo(AccountStatus.ACTIVE);
    }

    @Test
    void shouldRespectProvidedId() {
        Account withId = Account.restore(AccountId.of("fixed-id"), "John",
            EmailAddress.of("john@example.com"), "SAVINGS", Money.zero(), AccountStatus.ACTIVE,
            LocalDateTime.now());

        Account saved = adapter.save(withId);

        assertThat(saved.getId().value()).isEqualTo("fixed-id");
        assertThat(adapter.existsById(AccountId.of("fixed-id"))).isTrue();
        assertThat(adapter.existsById(AccountId.of("other"))).isFalse();
    }

    @Test
    void shouldPaginateFindAll() {
        for (int i = 0; i < 5; i++) {
            adapter.save(sample("User" + i));
        }

        List<Account> firstPage = adapter.findAll(0, 2);

        assertThat(firstPage).hasSize(2);
    }

    @Test
    void shouldDeleteById() {
        Account saved = adapter.save(sample("Temp"));

        adapter.deleteById(saved.getId());

        assertThat(adapter.existsById(saved.getId())).isFalse();
    }

    @Test
    void shouldSearchByCriteriaWithLimit() {
        adapter.save(sample("Frozen", AccountStatus.FROZEN));
        adapter.save(sample("Active1"));
        adapter.save(sample("Active2"));

        List<Account> frozenOnly = adapter.search(new AccountSearchCriteria("FROZEN", null, null), 10);

        assertThat(frozenOnly).hasSize(1);
        assertThat(frozenOnly.get(0).getHolderName()).isEqualTo("Frozen");
        List<Account> capped = adapter.search(new AccountSearchCriteria(null, null, null), 1);
        assertThat(capped).hasSize(1);
    }

    @Test
    void mapperShouldHandleNulls() {
        assertThat(mapper.toModel(null)).isNull();
        assertThat(mapper.toEntity(null)).isNull();
        assertThat(mapper.idToString(null)).isNull();
        assertThat(mapper.emailToString(null)).isNull();
        assertThat(mapper.moneyToAmount(null)).isNull();
    }
}
