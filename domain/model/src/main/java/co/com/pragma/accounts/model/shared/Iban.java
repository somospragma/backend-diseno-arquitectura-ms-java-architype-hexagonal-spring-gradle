package co.com.pragma.accounts.model.shared;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * IBAN (ISO 13616). Se normaliza (sin espacios, mayusculas) y se valida:
 * 15-34 caracteres, pais de 2 letras, digitos de control y modulo 97 == 1.
 */
public record Iban(String value) implements ValueObject {

    private static final Pattern FORMAT = Pattern.compile("^[A-Z]{2}[0-9]{2}[A-Z0-9]{11,30}$");
    private static final int MIN_LENGTH = 15;
    private static final int MAX_LENGTH = 34;

    public Iban {
        if (value == null) {
            throw DomainValidation.invalid("iban", "IBAN must not be null");
        }
        value = value.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
        if (value.length() < MIN_LENGTH || value.length() > MAX_LENGTH || !FORMAT.matcher(value).matches()) {
            throw DomainValidation.invalid("iban", "IBAN format is invalid (ISO 13616)");
        }
        if (mod97(value.substring(4) + value.substring(0, 4)) != 1) {
            throw DomainValidation.invalid("iban", "IBAN check digits are invalid");
        }
    }

    public static Iban of(String value) {
        return new Iban(value);
    }

    /** Construye un IBAN valido calculando los digitos de control a partir del BBAN. */
    public static Iban fromBban(String countryCode, String bban) {
        if (countryCode == null || !countryCode.matches("[A-Z]{2}") || bban == null || !bban.matches("[A-Z0-9]{11,30}")) {
            throw DomainValidation.invalid("iban", "Country or BBAN is invalid");
        }
        int check = 98 - mod97(bban + countryCode + "00");
        return new Iban(countryCode + (check < 10 ? "0" : "") + check + bban);
    }

    public String countryCode() {
        return value.substring(0, 2);
    }

    /** Representacion impresa en grupos de 4 caracteres. */
    public String formatted() {
        return value.replaceAll("(.{4})(?=.)", "$1 ");
    }

    private static int mod97(String text) {
        int remainder = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            int digitValue = Character.isDigit(c) ? c - '0' : c - 'A' + 10;
            remainder = digitValue > 9
                ? (remainder * 100 + digitValue) % 97
                : (remainder * 10 + digitValue) % 97;
        }
        return remainder;
    }
}
