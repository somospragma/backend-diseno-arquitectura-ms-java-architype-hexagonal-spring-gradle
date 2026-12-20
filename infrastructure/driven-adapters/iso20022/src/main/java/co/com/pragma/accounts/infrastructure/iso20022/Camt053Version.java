package co.com.pragma.accounts.infrastructure.iso20022;

import java.util.Locale;

/**
 * Versiones de camt.053 (BankToCustomerStatement) soportadas por el perfil ISO 20022.
 * La v13 (2024/2025) es la version por defecto; la v08 (2018/2019) se mantiene para clientes
 * CBPR+ que aun no migraron. Ambas comparten los campos que usa el arquetipo
 * (GrpHdr/MsgId, GrpHdr/CreDtTm, Stmt/Id, Stmt/Acct/Id/IBAN y Stmt/Bal CLBD); solo cambia
 * el namespace y los tipos envolventes del modelo Prowide.
 */
public enum Camt053Version {

    /** camt.053.001.13: version por defecto. */
    V13(13),
    /** camt.053.001.08: soportada para clientes CBPR+. */
    V08(8);

    /** Version por defecto del perfil. */
    public static final Camt053Version DEFAULT = V13;

    private static final String NAMESPACE_PREFIX = "urn:iso:std:iso:20022:tech:xsd:";
    private static final String XSD_DIRECTORY = "iso20022/xsd/";

    private final int number;

    Camt053Version(int number) {
        this.number = number;
    }

    /** Numero de version: 13 o 8. */
    public int number() {
        return number;
    }

    /** Identificador del mensaje, p. ej. {@code camt.053.001.13}. */
    public String messageId() {
        return String.format(Locale.ROOT, "camt.053.001.%02d", number);
    }

    /** Namespace XML del documento, p. ej. {@code urn:iso:std:iso:20022:tech:xsd:camt.053.001.13}. */
    public String namespace() {
        return NAMESPACE_PREFIX + messageId();
    }

    /** Ruta en el classpath del XSD oficial (copiado de contracts/iso20022 durante el build). */
    public String xsdResource() {
        return XSD_DIRECTORY + messageId() + ".xsd";
    }

    /**
     * Interpreta el valor de {@code iso20022.camt053.version}: "13", "8" o "08".
     *
     * @throws IllegalArgumentException si el valor no corresponde a una version soportada
     */
    public static Camt053Version parse(String text) {
        String value = text == null ? "" : text.trim();
        try {
            int parsed = Integer.parseInt(value, 10);
            for (Camt053Version candidate : values()) {
                if (candidate.number == parsed) {
                    return candidate;
                }
            }
        } catch (NumberFormatException ignored) {
            // cae al error de abajo
        }
        throw new IllegalArgumentException(
            "Unsupported iso20022.camt053.version '" + value + "' (supported: 13 (default), 08)");
    }
}
