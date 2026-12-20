package co.com.pragma.accounts.infrastructure.bian;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/** Cuerpo de CurrentAccountFacility/Control (subconjunto de ControlCurrentAccountFacility). */
@BianSchema("ControlCurrentAccountFacility")
public record ControlCurrentAccountFacilityRequest(
    @NotNull @Valid @JsonProperty("AccountStatus") AccountStatusDto accountStatus) {
}
