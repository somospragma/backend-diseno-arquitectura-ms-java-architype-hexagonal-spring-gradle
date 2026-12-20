package co.com.pragma.accounts.infrastructure.bian;

import co.com.pragma.accounts.infrastructure.helpers.masking.DataMasker;
import co.com.pragma.accounts.model.accounts.AccountCommand;
import co.com.pragma.accounts.model.accounts.AccountPatchCommand;
import co.com.pragma.accounts.model.accounts.account.Account;
import co.com.pragma.accounts.model.sensitive.Sensitive;
import java.math.BigDecimal;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * Mapeo BIAN DTO &lt;-&gt; comandos/vistas de dominio. MapStruct ensambla la
 * respuesta; las conversiones propias de BIAN son metodos default.
 * El schema oficial de Balance no tiene un campo de importe, por eso Initiate
 * abre la cuenta con saldo cero y Retrieve no expone saldo.
 */
@Mapper(componentModel = "spring")
public interface BianAccountMapper {

    @Mapping(target = "currentAccountNumber", expression = "java(identification(account))")
    @Mapping(target = "customerReference", expression = "java(customer(account))")
    @Mapping(target = "accountType", expression = "java(type(account))")
    @Mapping(target = "accountStatus", expression = "java(status(account))")
    RetrieveCurrentAccountFacilityResponse toResponse(Account account);

    default AccountCommand toCommand(InitiateCurrentAccountFacilityRequest request) {
        return new AccountCommand(
            request.currentAccountNumber().name(),
            request.customerReference().itemInventoryType(),
            request.accountType().currentaccounttypevalues(),
            BigDecimal.ZERO);
    }

    default AccountPatchCommand toUpdateCommand(UpdateCurrentAccountFacilityRequest request) {
        return new AccountPatchCommand(
            request.currentAccountNumber() == null ? null : request.currentAccountNumber().name(),
            request.customerReference() == null ? null : request.customerReference().itemInventoryType(),
            request.accountType() == null ? null : request.accountType().currentaccounttypevalues(),
            null,
            null);
    }

    default AccountPatchCommand toControlCommand(ControlCurrentAccountFacilityRequest request) {
        return new AccountPatchCommand(null, null, null, null,
            BianStatusMapping.toDomain(request.accountStatus().accountstatustypevalues()).name());
    }

    default AccountIdentificationDto identification(Account account) {
        return new AccountIdentificationDto(account.getId().value(), account.getHolderName());
    }

    // El email (PII) se enmascara tambien en BIAN (DSC-O-003).
    default CustomerReferenceDto customer(Account account) {
        return account.getEmail() == null
            ? null
            : new CustomerReferenceDto(
                DataMasker.mask(account.getEmail().value(), Sensitive.Strategy.EMAIL));
    }

    default AccountTypeDto type(Account account) {
        return new AccountTypeDto(account.getAccountType());
    }

    default AccountStatusDto status(Account account) {
        return account.getStatus() == null
            ? null
            : new AccountStatusDto(BianStatusMapping.toBian(account.getStatus()));
    }
}
