package co.com.pragma.accounts.model.shared;

import java.util.Currency;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Codigo de moneda ISO 4217 (3 letras mayusculas). Lista cerrada: monedas de
 * {@link Currency#getAvailableCurrencies()} con unidad menor definida
 * (se excluyen pseudo-monedas como XXX, XAU o XDR).
 */
public record CurrencyCode(String value) implements ValueObject {

    private static final Pattern FORMAT = Pattern.compile("^[A-Z]{3}$");

    private static final Set<String> ACTIVE_CODES = Currency.getAvailableCurrencies().stream()
        .filter(c -> c.getDefaultFractionDigits() >= 0)
        .map(Currency::getCurrencyCode)
        .collect(Collectors.toUnmodifiableSet());

    public CurrencyCode {
        if (value == null || !FORMAT.matcher(value).matches()) {
            throw DomainValidation.invalid("currency", "Currency must be 3 uppercase letters (ISO 4217)");
        }
        if (!ACTIVE_CODES.contains(value)) {
            throw DomainValidation.invalid("currency", "Unknown ISO 4217 currency: " + value);
        }
    }

    public static CurrencyCode of(String value) {
        return new CurrencyCode(value);
    }

    /** Numero de decimales de la unidad menor (ISO 4217): 2 por defecto, 0 JPY/KRW/CLP, 3 BHD/KWD... */
    public int minorUnits() {
        return Currency.getInstance(value).getDefaultFractionDigits();
    }

    /** Codigos activos soportados (util para generadores de pruebas). */
    public static Set<String> supportedCodes() {
        return ACTIVE_CODES;
    }
}
