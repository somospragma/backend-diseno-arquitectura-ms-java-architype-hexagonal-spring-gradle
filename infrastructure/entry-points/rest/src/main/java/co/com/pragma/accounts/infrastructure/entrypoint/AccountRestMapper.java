package co.com.pragma.accounts.infrastructure.entrypoint;

import co.com.pragma.accounts.infrastructure.helpers.masking.DataMasker;
import co.com.pragma.accounts.model.accounts.AccountCommand;
import co.com.pragma.accounts.model.accounts.AccountPatchCommand;
import co.com.pragma.accounts.model.accounts.AccountSearchCriteria;
import co.com.pragma.accounts.model.accounts.account.Account;
import co.com.pragma.accounts.model.accounts.account.AccountId;
import co.com.pragma.accounts.model.accounts.account.EmailAddress;
import co.com.pragma.accounts.model.accounts.account.Money;
import co.com.pragma.accounts.model.sensitive.Sensitive;
import java.math.BigDecimal;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface AccountRestMapper {

    // POST/PUT: el body se traduce a un comando; el agregado valida y construye los value objects.
    @Mapping(target = "balance", source = "initialBalance")
    AccountCommand toCommand(AccountRequest request);

    // PATCH: mapea solo los campos del parche; el caso de uso ignora los nulos/en blanco.
    AccountPatchCommand toPatchCommand(AccountPatchRequest request);

    AccountSearchCriteria toCriteria(AccountSearchRequest request);

    // El email (PII) se enmascara en la respuesta (DSC-O-003): nunca se expone completo.
    @Mapping(target = "email", source = "email", qualifiedByName = "maskEmail")
    AccountResponse toResponse(Account account);

    default String idToString(AccountId id) {
        return id == null ? null : id.value();
    }

    default BigDecimal moneyToAmount(Money money) {
        return money == null ? null : money.amount();
    }

    @Named("maskEmail")
    default String maskEmail(EmailAddress email) {
        return email == null ? null : DataMasker.mask(email.value(), Sensitive.Strategy.EMAIL);
    }
}
