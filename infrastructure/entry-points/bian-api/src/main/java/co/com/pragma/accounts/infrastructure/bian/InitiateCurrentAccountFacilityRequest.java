package co.com.pragma.accounts.infrastructure.bian;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/** Cuerpo de CurrentAccountFacility/Initiate (subconjunto de InitiateCurrentAccountFacility). */
@BianSchema("InitiateCurrentAccountFacility")
public record InitiateCurrentAccountFacilityRequest(
    @NotNull @Valid @JsonProperty("CurrentAccountNumber") AccountIdentificationDto currentAccountNumber,
    @NotNull @Valid @JsonProperty("CustomerReference") CustomerReferenceDto customerReference,
    @NotNull @Valid @JsonProperty("AccountType") AccountTypeDto accountType) {
}
