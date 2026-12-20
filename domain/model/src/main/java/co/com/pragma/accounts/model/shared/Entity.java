package co.com.pragma.accounts.model.shared;

import java.util.Objects;

/**
 * Entidad DDD: se identifica por su id (no por sus atributos). Dos entidades
 * del mismo tipo con el mismo id son la misma entidad.
 *
 * @param <ID> tipo del identificador (normalmente un value object)
 */
public abstract class Entity<ID> {

    private final ID id;

    protected Entity(ID id) {
        this.id = Objects.requireNonNull(id, "id");
    }

    public ID getId() {
        return id;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        return id.equals(((Entity<?>) other).id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
