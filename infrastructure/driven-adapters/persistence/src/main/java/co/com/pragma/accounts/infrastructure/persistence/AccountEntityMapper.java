package co.com.pragma.accounts.infrastructure.persistence;

import co.com.pragma.accounts.model.accounts.account.Account;
import co.com.pragma.accounts.model.accounts.account.AccountId;
import co.com.pragma.accounts.model.accounts.account.AccountStatus;
import co.com.pragma.accounts.model.accounts.account.EmailAddress;
import co.com.pragma.accounts.model.accounts.account.Money;
import java.math.BigDecimal;
import org.mapstruct.Mapper;

/**
 * Mapeo dominio &lt;-&gt; entidad JPA con MapStruct. toEntity lo genera MapStruct
 * (con los metodos de conversion de value objects); toModel rehidrata el
 * agregado con su fabrica restore (el agregado no tiene constructor publico ni
 * setters, por eso no se puede generar).
 */
@Mapper(componentModel = "spring")
public interface AccountEntityMapper {

    AccountEntity toEntity(Account account);

    default Account toModel(AccountEntity entity) {
        if (entity == null) {
            return null;
        }
        return Account.restore(
            AccountId.of(entity.getId()),
            entity.getHolderName(),
            EmailAddress.of(entity.getEmail()),
            entity.getAccountType(),
            Money.of(entity.getBalance()),
            AccountStatus.parse(entity.getStatus()),
            entity.getCreatedAt());
    }

    default String idToString(AccountId id) {
        return id == null ? null : id.value();
    }

    default String emailToString(EmailAddress email) {
        return email == null ? null : email.value();
    }

    default BigDecimal moneyToAmount(Money money) {
        return money == null ? null : money.amount();
    }
}
