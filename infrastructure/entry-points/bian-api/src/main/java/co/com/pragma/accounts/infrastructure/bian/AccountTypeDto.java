package co.com.pragma.accounts.infrastructure.bian;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Schema Currentaccounttypevalues: el tipo de cuenta se transporta como texto. */
@BianSchema("Currentaccounttypevalues")
public record AccountTypeDto(@JsonProperty("Currentaccounttypevalues") String currentaccounttypevalues) {
}
