package co.com.pragma.accounts.model.accounts.account;

import org.jspecify.annotations.Nullable;
import co.com.pragma.accounts.model.accounts.account.event.AccountDeleted;
import co.com.pragma.accounts.model.accounts.account.event.AccountOpened;
import co.com.pragma.accounts.model.accounts.account.event.AccountUpdated;
import co.com.pragma.accounts.model.shared.AggregateRoot;
import co.com.pragma.accounts.model.shared.DomainValidation;
import java.time.LocalDateTime;

/**
 * Agregado raiz Account (bounded context Accounts). Duena de sus invariantes:
 * titular y tipo no vacios, email valido, saldo no negativo y estado conocido.
 * No expone setters; el estado cambia solo mediante metodos de negocio que
 * registran el evento de dominio correspondiente.
 */
public final class Account extends AggregateRoot<AccountId> {

    private String holderName;
    private @Nullable EmailAddress email;
    private String accountType;
    private @Nullable Money balance;
    private @Nullable AccountStatus status;
    private final @Nullable LocalDateTime createdAt;

    private Account(AccountId id, String holderName, @Nullable EmailAddress email, String accountType,
                    @Nullable Money balance, @Nullable AccountStatus status,
                    @Nullable LocalDateTime createdAt) {
        super(id);
        this.holderName = holderName;
        this.email = email;
        this.accountType = accountType;
        this.balance = balance;
        this.status = status;
        this.createdAt = createdAt;
    }

    /** Abre una cuenta nueva (estado ACTIVE) y registra {@link AccountOpened}. */
    public static Account open(AccountId id, String holderName, EmailAddress email,
                               String accountType, Money balance) {
        return open(id, holderName, email, accountType, balance, LocalDateTime.now());
    }

    /** Variante con fecha de creacion explicita (pruebas). */
    public static Account open(AccountId id, String holderName, EmailAddress email,
                               String accountType, Money balance, LocalDateTime createdAt) {
        Account account = new Account(id,
            DomainValidation.requireNonBlank(holderName, "holderName"),
            requireEmail(email),
            DomainValidation.requireNonBlank(accountType, "accountType"),
            requireBalance(balance),
            AccountStatus.ACTIVE,
            createdAt);
        account.registerEvent(AccountOpened.of(id.value()));
        return account;
    }

    /**
     * Rehidrata una cuenta desde un snapshot (persistencia o servicio externo).
     * NO valida ni registra eventos; los campos opcionales pueden ser nulos
     * cuando el origen solo conoce un subconjunto (p.ej. respuesta gRPC).
     */
    public static Account restore(AccountId id, String holderName, @Nullable EmailAddress email,
                                  String accountType, @Nullable Money balance,
                                  @Nullable AccountStatus status, @Nullable LocalDateTime createdAt) {
        return new Account(id, holderName, email, accountType, balance, status, createdAt);
    }

    /** Reemplazo total (PUT): conserva id, estado y fecha de creacion. Registra {@link AccountUpdated}. */
    public void replace(String newHolderName, EmailAddress newEmail, String newAccountType,
                        Money newBalance) {
        this.holderName = DomainValidation.requireNonBlank(newHolderName, "holderName");
        this.email = requireEmail(newEmail);
        this.accountType = DomainValidation.requireNonBlank(newAccountType, "accountType");
        this.balance = requireBalance(newBalance);
        registerEvent(AccountUpdated.of(getId().value()));
    }

    /**
     * Actualizacion parcial (PATCH): solo aplica los valores no nulos. Registra
     * {@link AccountUpdated}.
     */
    public void applyPatch(@Nullable String newHolderName, @Nullable EmailAddress newEmail,
                           @Nullable String newAccountType, @Nullable Money newBalance,
                           @Nullable AccountStatus newStatus) {
        if (newHolderName != null) {
            this.holderName = DomainValidation.requireNonBlank(newHolderName, "holderName");
        }
        if (newEmail != null) {
            this.email = newEmail;
        }
        if (newAccountType != null) {
            this.accountType = DomainValidation.requireNonBlank(newAccountType, "accountType");
        }
        if (newBalance != null) {
            this.balance = newBalance;
        }
        if (newStatus != null) {
            this.status = newStatus;
        }
        registerEvent(AccountUpdated.of(getId().value()));
    }

    /** Marca la cuenta como eliminada: registra {@link AccountDeleted}. */
    public void delete() {
        registerEvent(AccountDeleted.of(getId().value()));
    }

    public String getHolderName() {
        return holderName;
    }

    public @Nullable EmailAddress getEmail() {
        return email;
    }

    public String getAccountType() {
        return accountType;
    }

    public @Nullable Money getBalance() {
        return balance;
    }

    public @Nullable AccountStatus getStatus() {
        return status;
    }

    public @Nullable LocalDateTime getCreatedAt() {
        return createdAt;
    }

    private static EmailAddress requireEmail(@Nullable EmailAddress email) {
        if (email == null) {
            throw DomainValidation.invalid("email", "email must not be null");
        }
        return email;
    }

    private static Money requireBalance(@Nullable Money balance) {
        if (balance == null) {
            throw DomainValidation.invalid("balance", "balance must not be null");
        }
        return balance;
    }
}
