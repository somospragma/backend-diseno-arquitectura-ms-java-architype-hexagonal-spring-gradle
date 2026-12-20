package co.com.pragma.accounts.infrastructure.iso20022;

import co.com.pragma.accounts.model.accounts.BalanceStatement;
import co.com.pragma.accounts.model.shared.DomainValidation;
import co.com.pragma.accounts.model.shared.Iban;
import co.com.pragma.accounts.model.shared.MonetaryAmount;
import com.prowidesoftware.swift.model.mx.MxCamt05300108;
import com.prowidesoftware.swift.model.mx.MxCamt05300113;
import com.prowidesoftware.swift.model.mx.dic.AccountIdentification4Choice;
import com.prowidesoftware.swift.model.mx.dic.AccountStatement14;
import com.prowidesoftware.swift.model.mx.dic.AccountStatement9;
import com.prowidesoftware.swift.model.mx.dic.ActiveOrHistoricCurrencyAndAmount;
import com.prowidesoftware.swift.model.mx.dic.BalanceType10Choice;
import com.prowidesoftware.swift.model.mx.dic.BalanceType13;
import com.prowidesoftware.swift.model.mx.dic.BankToCustomerStatementV08;
import com.prowidesoftware.swift.model.mx.dic.BankToCustomerStatementV13;
import com.prowidesoftware.swift.model.mx.dic.CashAccount39;
import com.prowidesoftware.swift.model.mx.dic.CashAccount43;
import com.prowidesoftware.swift.model.mx.dic.CashBalance8;
import com.prowidesoftware.swift.model.mx.dic.CreditDebitCode;
import com.prowidesoftware.swift.model.mx.dic.DateAndDateTime2Choice;
import com.prowidesoftware.swift.model.mx.dic.GroupHeader116;
import com.prowidesoftware.swift.model.mx.dic.GroupHeader81;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Codec dominio &lt;-&gt; camt.053 (BankToCustomerStatement) sobre los tipos de
 * prowide-iso20022. Un solo codigo parametrizado por {@link Camt053Version}: v13 (por defecto)
 * o v08. Los campos usados son estructuralmente iguales en ambas versiones (GrpHdr/MsgId,
 * GrpHdr/CreDtTm, Stmt/Id, Stmt/Acct/Id/IBAN y un Bal CLBD con Tp, Amt@Ccy, CdtDbtInd, Dt/Dt);
 * la unica diferencia son el namespace y los tipos envolventes de Prowide (GroupHeader,
 * AccountStatement, CashAccount). El Bal (CashBalance8) es el mismo tipo en las dos.
 * Es la capa anticorrupcion: el dominio nunca ve los tipos prowide.
 */
@Component
public class BalanceStatementCamt053Codec {

    /** Codigo de balance: saldo de cierre contabilizado (ClosingBooked). */
    public static final String CLOSING_BOOKED = "CLBD";

    private static final String FIELD = "camt.053";

    private final Camt053Version version;

    @Autowired
    public BalanceStatementCamt053Codec(Camt053Properties properties) {
        this(properties.resolveVersion());
    }

    public BalanceStatementCamt053Codec(Camt053Version version) {
        this.version = Objects.requireNonNull(version, "version");
    }

    /** Version de camt.053 con la que opera este codec. */
    public Camt053Version version() {
        return version;
    }

    /** Namespace del documento que emite y acepta este codec. */
    public String namespace() {
        return version.namespace();
    }

    /** Serializa el estado de saldo a XML camt.053 en la version configurada. */
    public String toXml(BalanceStatement statement) {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.SECONDS);
        String messageId = newId();
        String statementId = newId();
        AccountIdentification4Choice accountId = new AccountIdentification4Choice();
        accountId.setIBAN(statement.account().value());
        CashBalance8 balance = closingBalance(statement);
        return switch (version) {
            case V13 -> {
                GroupHeader116 header = new GroupHeader116();
                header.setMsgId(messageId);
                header.setCreDtTm(now);
                CashAccount43 account = new CashAccount43();
                account.setId(accountId);
                AccountStatement14 stmt = new AccountStatement14();
                stmt.setId(statementId);
                stmt.setCreDtTm(now);
                stmt.setAcct(account);
                stmt.addBal(balance);
                BankToCustomerStatementV13 body = new BankToCustomerStatementV13();
                body.setGrpHdr(header);
                body.addStmt(stmt);
                MxCamt05300113 mx = new MxCamt05300113();
                mx.setBkToCstmrStmt(body);
                yield mx.message();
            }
            case V08 -> {
                GroupHeader81 header = new GroupHeader81();
                header.setMsgId(messageId);
                header.setCreDtTm(now);
                CashAccount39 account = new CashAccount39();
                account.setId(accountId);
                AccountStatement9 stmt = new AccountStatement9();
                stmt.setId(statementId);
                stmt.setCreDtTm(now);
                stmt.setAcct(account);
                stmt.addBal(balance);
                BankToCustomerStatementV08 body = new BankToCustomerStatementV08();
                body.setGrpHdr(header);
                body.addStmt(stmt);
                MxCamt05300108 mx = new MxCamt05300108();
                mx.setBkToCstmrStmt(body);
                yield mx.message();
            }
        };
    }

    /**
     * Lee un camt.053 de la version configurada y reconstruye el estado de saldo (balance CLBD
     * del primer Stmt). Rechaza DTD/entidades y documentos con el namespace de otra version.
     */
    public BalanceStatement fromXml(String xml) {
        if (xml == null || xml.isBlank()) {
            throw DomainValidation.invalid(FIELD, "XML is required");
        }
        if (Camt053Documents.declaresDtdOrEntities(xml)) {
            throw DomainValidation.invalid(FIELD, "DTD and entities are not allowed");
        }
        if (!version.namespace().equals(Camt053Documents.rootNamespace(xml))) {
            throw DomainValidation.invalid(FIELD, "Document is not a valid " + version.messageId());
        }
        return switch (version) {
            case V13 -> readV13(xml);
            case V08 -> readV08(xml);
        };
    }

    private BalanceStatement readV13(String xml) {
        MxCamt05300113 mx;
        try {
            mx = MxCamt05300113.parse(xml);
        } catch (RuntimeException e) {
            throw DomainValidation.invalid(FIELD, "Document is not a valid " + version.messageId());
        }
        BankToCustomerStatementV13 body = required(mx == null ? null : mx.getBkToCstmrStmt(), "BkToCstmrStmt");
        if (body.getStmt().isEmpty()) {
            throw DomainValidation.invalid(FIELD, "Stmt is required");
        }
        AccountStatement14 stmt = body.getStmt().get(0);
        CashAccount43 account = required(stmt.getAcct(), "Stmt/Acct");
        return toDomain(account.getId(), stmt.getBal());
    }

    private BalanceStatement readV08(String xml) {
        MxCamt05300108 mx;
        try {
            mx = MxCamt05300108.parse(xml);
        } catch (RuntimeException e) {
            throw DomainValidation.invalid(FIELD, "Document is not a valid " + version.messageId());
        }
        BankToCustomerStatementV08 body = required(mx == null ? null : mx.getBkToCstmrStmt(), "BkToCstmrStmt");
        if (body.getStmt().isEmpty()) {
            throw DomainValidation.invalid(FIELD, "Stmt is required");
        }
        AccountStatement9 stmt = body.getStmt().get(0);
        CashAccount39 account = required(stmt.getAcct(), "Stmt/Acct");
        return toDomain(account.getId(), stmt.getBal());
    }

    /** Parte comun a ambas versiones: Stmt/Acct/Id/IBAN y Stmt/Bal CLBD. */
    private static BalanceStatement toDomain(AccountIdentification4Choice accountId, List<CashBalance8> balances) {
        String iban = required(required(accountId, "Stmt/Acct/Id").getIBAN(), "Stmt/Acct/Id/IBAN");
        CashBalance8 closing = balances.stream()
            .filter(b -> b.getTp() != null && b.getTp().getCdOrPrtry() != null
                && CLOSING_BOOKED.equals(b.getTp().getCdOrPrtry().getCd()))
            .findFirst()
            .orElseThrow(() -> DomainValidation.invalid(FIELD, "Bal with code CLBD is required"));
        ActiveOrHistoricCurrencyAndAmount amount = required(closing.getAmt(), "Stmt/Bal/Amt");
        var date = required(required(closing.getDt(), "Stmt/Bal/Dt").getDt(), "Stmt/Bal/Dt/Dt");
        return new BalanceStatement(
            Iban.of(iban),
            MonetaryAmount.of(required(amount.getValue(), "Stmt/Bal/Amt"), required(amount.getCcy(), "Stmt/Bal/Amt@Ccy")),
            date);
    }

    private static CashBalance8 closingBalance(BalanceStatement statement) {
        BalanceType10Choice code = new BalanceType10Choice();
        code.setCd(CLOSING_BOOKED);
        BalanceType13 balanceType = new BalanceType13();
        balanceType.setCdOrPrtry(code);
        ActiveOrHistoricCurrencyAndAmount amount = new ActiveOrHistoricCurrencyAndAmount();
        amount.setValue(statement.balance().amount());
        amount.setCcy(statement.balance().currency().value());
        DateAndDateTime2Choice date = new DateAndDateTime2Choice();
        date.setDt(statement.date());
        CashBalance8 balance = new CashBalance8();
        balance.setTp(balanceType);
        balance.setAmt(amount);
        balance.setCdtDbtInd(CreditDebitCode.CRDT);
        balance.setDt(date);
        return balance;
    }

    private static <T> T required(T value, String field) {
        if (value == null) {
            throw DomainValidation.invalid(FIELD, field + " is required");
        }
        return value;
    }

    /** Identificador de hasta 35 caracteres (Max35Text): UUID sin guiones (32). */
    private static String newId() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
