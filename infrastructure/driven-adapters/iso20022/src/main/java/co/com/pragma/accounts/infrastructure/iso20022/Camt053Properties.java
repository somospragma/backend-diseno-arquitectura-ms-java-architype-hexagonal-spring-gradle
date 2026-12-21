package co.com.pragma.accounts.infrastructure.iso20022;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuracion del perfil ISO 20022: {@code iso20022.camt053.version} (13 por defecto, 08).
 * Se valida al enlazar la propiedad: un valor no soportado impide el arranque (fail fast).
 */
@ConfigurationProperties(prefix = "iso20022.camt053")
public class Camt053Properties {

    /** Version de camt.053 a emitir y leer: "13" (por defecto) o "08". */
    private String version = String.valueOf(Camt053Version.DEFAULT.number());

    public String getVersion() {
        return version;
    }

    /** Valida en el momento del enlace; lanza IllegalArgumentException si no esta soportada. */
    public void setVersion(String version) {
        if (version == null) {
            throw new IllegalArgumentException("iso20022.camt053.version must not be empty");
        }
        Camt053Version.parse(version);
        this.version = version.trim();
    }

    /** Version resuelta y validada. */
    public Camt053Version resolveVersion() {
        return Camt053Version.parse(version);
    }
}
