package co.com.pragma.accounts.infrastructure.iso20022;

import co.com.pragma.accounts.model.accounts.BalanceStatement;
import co.com.pragma.accounts.ports.accounts.IBalanceStatementGateway;
import org.springframework.stereotype.Component;

/**
 * Adaptador (capa anticorrupcion) del puerto IBalanceStatementGateway: emite el estado de saldo
 * como camt.053 en la version configurada ({@code iso20022.camt053.version}, 13 por defecto)
 * y lo valida contra el XSD oficial de esa version. El dominio no importa este paquete
 * (regla ArchUnit).
 */
@Component
public class BalanceStatementIso20022Adapter implements IBalanceStatementGateway {

    private final BalanceStatementCamt053Codec codec;
    private final Camt053XsdValidator xsdValidator;

    public BalanceStatementIso20022Adapter(BalanceStatementCamt053Codec codec, Camt053XsdValidator xsdValidator) {
        this.codec = codec;
        this.xsdValidator = xsdValidator;
    }

    @Override
    public String issue(BalanceStatement statement) {
        String xml = codec.toXml(statement);
        if (xsdValidator.isAvailable()) {
            xsdValidator.validate(xml);
        }
        return xml;
    }
}
