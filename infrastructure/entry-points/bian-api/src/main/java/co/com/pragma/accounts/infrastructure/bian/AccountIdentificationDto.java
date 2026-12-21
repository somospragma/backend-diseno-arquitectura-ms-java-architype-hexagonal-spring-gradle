package co.com.pragma.accounts.infrastructure.bian;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Subconjunto de AccountIdentification: Account (id de la cuenta) y Name (titular). */
@BianSchema("AccountIdentification")
public record AccountIdentificationDto(
    @JsonProperty("Account") String account,
    @JsonProperty("Name") String name) {
}
