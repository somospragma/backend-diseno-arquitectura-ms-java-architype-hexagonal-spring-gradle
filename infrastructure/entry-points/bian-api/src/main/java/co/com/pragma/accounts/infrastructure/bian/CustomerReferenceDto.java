package co.com.pragma.accounts.infrastructure.bian;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Subconjunto de ItemInventory usado como CustomerReference. El dominio no tiene
 * id de cliente: el contacto (email, PII) viaja en ItemInventoryType y se
 * enmascara en las respuestas.
 */
@BianSchema("ItemInventory")
public record CustomerReferenceDto(@JsonProperty("ItemInventoryType") String itemInventoryType) {
}
