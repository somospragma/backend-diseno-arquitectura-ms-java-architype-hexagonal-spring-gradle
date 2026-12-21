package co.com.pragma.accounts.infrastructure.persistence;

import co.com.pragma.accounts.model.accounts.AccountSearchCriteria;
import co.com.pragma.accounts.model.accounts.account.Account;
import co.com.pragma.accounts.model.accounts.account.AccountId;
import co.com.pragma.accounts.ports.accounts.IAccountRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

/**
 * Adapter de persistencia JPA que implementa el puerto IAccountRepository.
 * El id lo asigna el dominio (AccountId.generate) al abrir la cuenta. Expone
 * la paginacion con tope mediante Pageable (nunca findAll() sin limite).
 */
@Repository
@RequiredArgsConstructor
public class AccountJpaAdapter implements IAccountRepository {

    private final AccountJpaRepository repository;
    private final AccountEntityMapper mapper;

    @Override
    public Account save(Account account) {
        AccountEntity saved = repository.save(mapper.toEntity(account));
        return mapper.toModel(saved);
    }

    @Override
    public Optional<Account> findById(AccountId id) {
        return repository.findById(id.value()).map(mapper::toModel);
    }

    @Override
    public List<Account> findAll(int page, int size) {
        return repository.findAll(PageRequest.of(page, size)).stream()
            .map(mapper::toModel)
            .toList();
    }

    @Override
    public void deleteById(AccountId id) {
        repository.deleteById(id.value());
    }

    @Override
    public boolean existsById(AccountId id) {
        return repository.existsById(id.value());
    }

    @Override
    public List<Account> search(AccountSearchCriteria criteria, int limit) {
        return repository.search(
                criteria.status(),
                criteria.accountType(),
                criteria.holderName(),
                PageRequest.of(0, Math.max(1, limit)))
            .stream()
            .map(mapper::toModel)
            .toList();
    }
}
