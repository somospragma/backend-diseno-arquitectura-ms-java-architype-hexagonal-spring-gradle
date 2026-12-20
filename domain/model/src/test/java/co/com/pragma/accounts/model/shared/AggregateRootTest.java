package co.com.pragma.accounts.model.shared;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class AggregateRootTest {

    record Ping(String eventId, Instant occurredAt, String aggregateId) implements DomainEvent {
        @Override
        public String type() {
            return "PING";
        }

        @Override
        public int schemaVersion() {
            return 1;
        }
    }

    static final class Sample extends AggregateRoot<String> {
        Sample(String id) {
            super(id);
        }

        void ping() {
            registerEvent(new Ping("e-" + pendingCounter++, Instant.EPOCH, getId()));
        }

        private int pendingCounter;
    }

    static final class Child extends Entity<String> {
        Child(String id) {
            super(id);
        }
    }

    @Test
    void pullEventsShouldReturnImmutableCopyAndClear() {
        Sample sample = new Sample("a-1");
        sample.ping();
        sample.ping();

        List<DomainEvent> pulled = sample.pullEvents();

        assertEquals(2, pulled.size());
        assertEquals("PING", pulled.get(0).type());
        assertThrows(UnsupportedOperationException.class, () -> pulled.add(new Ping("x", Instant.EPOCH, "a-1")));
        assertTrue(sample.pullEvents().isEmpty());
    }

    @Test
    void pullEventsShouldKeepOrder() {
        Sample sample = new Sample("a-1");
        sample.ping();
        sample.ping();
        assertEquals(List.of("e-0", "e-1"), sample.pullEvents().stream().map(DomainEvent::eventId).toList());
    }

    @Test
    void entitiesShouldBeEqualByIdentity() {
        assertEquals(new Sample("a-1"), new Sample("a-1"));
        assertEquals(new Sample("a-1").hashCode(), new Sample("a-1").hashCode());
        assertNotEquals(new Sample("a-1"), new Sample("a-2"));
        assertNotEquals(new Sample("a-1"), new Child("a-1"));
        assertNotEquals(new Sample("a-1"), null);
        Sample same = new Sample("a-3");
        assertEquals(same, same);
    }

    @Test
    void entityShouldRequireId() {
        assertThrows(NullPointerException.class, () -> new Child(null));
    }
}
