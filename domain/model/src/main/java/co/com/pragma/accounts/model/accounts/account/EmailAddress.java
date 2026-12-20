package co.com.pragma.accounts.model.accounts.account;

import co.com.pragma.accounts.model.sensitive.Sensitive;
import co.com.pragma.accounts.model.shared.DomainValidation;
import co.com.pragma.accounts.model.shared.ValueObject;
import java.util.regex.Pattern;

/**
 * Correo electronico del titular (value object). Dato sensible (PII): se
 * enmascara en logs y respuestas.
 */
public record EmailAddress(
    @Sensitive(value = Sensitive.Classification.PII, strategy = Sensitive.Strategy.EMAIL)
    String value) implements ValueObject {

    private static final int MAX_LENGTH = 254;
    private static final Pattern FORMAT = Pattern.compile("^[^@\\s]+@[^@\\s]+$");

    public EmailAddress {
        DomainValidation.requireNonBlank(value, "email");
        if (value.length() > MAX_LENGTH || !FORMAT.matcher(value).matches()) {
            throw DomainValidation.invalid("email", "Email format is invalid");
        }
    }

    public static EmailAddress of(String value) {
        return new EmailAddress(value);
    }
}
