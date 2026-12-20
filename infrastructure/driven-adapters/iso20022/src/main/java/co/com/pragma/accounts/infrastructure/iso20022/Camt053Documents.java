package co.com.pragma.accounts.infrastructure.iso20022;

import java.io.StringReader;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

/** Utilidades XML seguras (sin DTD ni entidades externas) para el perfil camt.053. */
final class Camt053Documents {

    private Camt053Documents() {
    }

    /** Namespace del elemento raiz, o null si el texto no es XML bien formado o no tiene namespace. */
    static String rootNamespace(String xml) {
        if (xml == null) {
            return null;
        }
        try {
            XMLInputFactory factory = XMLInputFactory.newFactory();
            factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
            factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
            XMLStreamReader reader = factory.createXMLStreamReader(new StringReader(xml));
            try {
                while (reader.hasNext()) {
                    if (reader.next() == XMLStreamConstants.START_ELEMENT) {
                        return reader.getNamespaceURI();
                    }
                }
            } finally {
                reader.close();
            }
        } catch (XMLStreamException | RuntimeException e) {
            return null;
        }
        return null;
    }

    /** Verdadero si el texto declara un DOCTYPE o una ENTITY (vector XXE). */
    static boolean declaresDtdOrEntities(String xml) {
        return xml.contains("<!DOCTYPE") || xml.contains("<!ENTITY");
    }
}
