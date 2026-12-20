package co.com.pragma.accounts.infrastructure.bian;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;

/** Cuerpo de CurrentAccountFacility/Update (subconjunto de UpdateCurrentAccountFacility); todo opcional. */
@BianSchema("UpdateCurrentAccountFacility")
public record UpdateCurrentAccountFacilityRequest(
    @Valid @JsonProperty("CurrentAccountNumber") AccountIdentificationDto currentAccountNumber,
    @Valid @JsonProperty("CustomerReference") CustomerReferenceDto customerReference,
    @Valid @JsonProperty("AccountType") AccountTypeDto accountType) {
}
