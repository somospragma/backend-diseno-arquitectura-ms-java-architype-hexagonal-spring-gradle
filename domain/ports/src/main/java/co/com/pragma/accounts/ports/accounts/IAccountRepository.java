package co.com.pragma.accounts.ports.accounts;

import co.com.pragma.accounts.model.accounts.AccountSearchCriteria;
import co.com.pragma.accounts.model.accounts.account.Account;
import co.com.pragma.accounts.model.accounts.account.AccountId;
import java.util.List;
import java.util.Optional;

/**
 * Puerto repositorio del agregado Account (un repositorio por raiz). Recibe y
 * devuelve la raiz completa; nunca entidades internas. Tipos de retorno planos
 * (imperativo): nunca Mono/Flux. La paginacion se hace con offset/limit y el
 * adapter aplica un tope maximo para evitar full scans sin control.
 */
public interface IAccountRepository {

    Account save(Account account);

    Optional<Account> findById(AccountId id);

    List<Account> findAll(int page, int size);

    void deleteById(AccountId id);

    boolean existsById(AccountId id);

    /** Busqueda por criterios (usada por el metodo HTTP QUERY), con tope. */
    List<Account> search(AccountSearchCriteria criteria, int limit);
}
