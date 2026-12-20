package co.com.pragma.accounts.infrastructure.bian;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Respuesta de Initiate/Update/Control/Retrieve (subconjunto de RetrieveCurrentAccountFacility). */
@BianSchema("RetrieveCurrentAccountFacility")
public record RetrieveCurrentAccountFacilityResponse(
    @JsonProperty("CurrentAccountNumber") AccountIdentificationDto currentAccountNumber,
    @JsonProperty("CustomerReference") CustomerReferenceDto customerReference,
    @JsonProperty("AccountType") AccountTypeDto accountType,
    @JsonProperty("AccountStatus") AccountStatusDto accountStatus) {
}
