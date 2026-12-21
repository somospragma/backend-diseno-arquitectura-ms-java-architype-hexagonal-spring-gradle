package co.com.pragma.accounts.infrastructure.iso20022;

import co.com.pragma.accounts.model.exception.ErrorCatalog;
import co.com.pragma.accounts.model.exception.TechnicalException;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.net.URL;
import java.util.Objects;
import javax.xml.XMLConstants;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.xml.sax.SAXException;

/**
 * Valida un camt.053 contra el XSD oficial de la version configurada (FIN-O-010). El XSD se
 * toma del classpath ({@code iso20022/xsd/camt.053.001.<ver>.xsd}), copiado en el build desde
 * {@code contracts/iso20022/} (versionado con sha256 en {@code contracts/iso20022/SOURCE}).
 * Con el constructor de produccion, si el recurso falta el arranque falla (fail fast).
 */
@Component
public class Camt053XsdValidator {

    private final Camt053Version version;
    private final Schema schema;

    @Autowired
    public Camt053XsdValidator(Camt053Properties properties) {
        this(properties.resolveVersion());
    }

    /** Usa el XSD empaquetado en el classpath; falla si no esta. */
    public Camt053XsdValidator(Camt053Version version) {
        this(version, requireBundled(version));
    }

    /** Usa el XSD de {@code schemaUrl}; si es null, el validador queda no disponible (solo tests). */
    public Camt053XsdValidator(Camt053Version version, URL schemaUrl) {
        this.version = Objects.requireNonNull(version, "version");
        this.schema = schemaUrl == null ? null : load(schemaUrl);
    }

    /** URL del XSD oficial empaquetado en el classpath para la version, o null si no esta. */
    public static URL bundledResource(Camt053Version version) {
        return Camt053XsdValidator.class.getClassLoader().getResource(version.xsdResource());
    }

    public Camt053Version version() {
        return version;
    }

    public boolean isAvailable() {
        return schema != null;
    }

    /** Valida el documento; lanza TechnicalException si no cumple el XSD (el XML lo genera este servicio). */
    public void validate(String xml) {
        if (schema == null) {
            throw new IllegalStateException("XSD oficial no presente: ver docs/profiles.md");
        }
        try {
            Validator validator = schema.newValidator();
            validator.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            validator.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            validator.validate(new StreamSource(new StringReader(xml)));
        } catch (SAXException | IOException e) {
            throw new TechnicalException(ErrorCatalog.UNEXPECTED_ERROR.code(),
                "camt.053 does not comply with the XSD of " + version.messageId(), e);
        }
    }

    private static URL requireBundled(Camt053Version version) {
        URL url = bundledResource(Objects.requireNonNull(version, "version"));
        if (url == null) {
            throw new IllegalStateException("XSD " + version.xsdResource()
                + " not found in the classpath; check the resources of the iso20022 module (see docs/profiles.md)");
        }
        return url;
    }

    private static Schema load(URL schemaUrl) {
        try (InputStream in = schemaUrl.openStream()) {
            SchemaFactory factory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            return factory.newSchema(new StreamSource(in, schemaUrl.toExternalForm()));
        } catch (SAXException | IOException e) {
            throw new IllegalStateException("Invalid XSD: " + schemaUrl, e);
        }
    }
}
