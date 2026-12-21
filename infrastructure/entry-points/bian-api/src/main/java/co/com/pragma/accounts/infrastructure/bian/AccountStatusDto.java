package co.com.pragma.accounts.infrastructure.bian;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Schema Accountstatustypevalues (Enabled, Disabled, Deleted, Proforma, Pending). */
@BianSchema("Accountstatustypevalues")
public record AccountStatusDto(@JsonProperty("Accountstatustypevalues") String accountstatustypevalues) {
}
