package co.com.pragma.accounts.infrastructure.kafka;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.com.pragma.accounts.ports.accounts.IIdempotencyStore;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.AbstractMessageListenerContainer;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.SendResult;

class KafkaEventConsumerTest {

    private static IIdempotencyStore inMemoryStore() {
        java.util.Set<String> seen = java.util.concurrent.ConcurrentHashMap.newKeySet();
        return new IIdempotencyStore() {
            @Override
            public boolean markIfFirst(String key, java.time.Duration ttl) {
                return seen.add(key);
            }

            @Override
            public boolean isMarked(String key) {
                return seen.contains(key);
            }
        };
    }

    private ConsumerRecord<String, String> record(long offset) {
        return new ConsumerRecord<>("accounts.events", 0, offset, "acc-1", "{\"e\":1}");
    }

    @Test
    void shouldAckAfterSuccessfulProcessing() {
        Acknowledgment ack = mock(Acknowledgment.class);
        Consumer<ConsumerRecord<String, String>> processor = rec -> { };
        KafkaEventConsumer consumer = new KafkaEventConsumer(processor, inMemoryStore());

        consumer.handleRecord(record(1L), ack);

        verify(ack).acknowledge();
    }

    @Test
    void shouldNotAckWhenProcessingFails() {
        Acknowledgment ack = mock(Acknowledgment.class);
        Consumer<ConsumerRecord<String, String>> processor = rec -> {
            throw new RuntimeException("boom");
        };
        KafkaEventConsumer consumer = new KafkaEventConsumer(processor, inMemoryStore());

        // El error llega al contenedor (reintentos y DLT); aqui no hay ack.
        assertThrows(RuntimeException.class, () -> consumer.handleRecord(record(2L), ack));

        verify(ack, never()).acknowledge();
    }

    @Test
    void shouldSkipDuplicateButAck() {
        Acknowledgment ack = mock(Acknowledgment.class);
        int[] processed = {0};
        Consumer<ConsumerRecord<String, String>> processor = rec -> processed[0]++;
        IIdempotencyStore store = inMemoryStore();
        KafkaEventConsumer consumer = new KafkaEventConsumer(processor, store);

        consumer.handleRecord(record(3L), ack);
        consumer.handleRecord(record(3L), ack);

        assertEquals(1, processed[0]);
        verify(ack, times(2)).acknowledge(); // ambos hacen ack; el duplicado no reprocesa
    }

    @Test
    void onMessageDelegatesToHandler() {
        Acknowledgment ack = mock(Acknowledgment.class);
        Consumer<ConsumerRecord<String, String>> processor = rec -> { };
        KafkaEventConsumer consumer = new KafkaEventConsumer(processor, inMemoryStore());

        consumer.onMessage(record(5L), ack);

        verify(ack).acknowledge();
    }

    @Test
    void dedupeTtlIsUsed() {
        // Verifica que el store recibe el TTL de deduplicacion (6h).
        Acknowledgment ack = mock(Acknowledgment.class);
        Duration[] captured = new Duration[1];
        IIdempotencyStore store = new IIdempotencyStore() {
            @Override
            public boolean markIfFirst(String key, Duration ttl) {
                captured[0] = ttl;
                return true;
            }

            @Override
            public boolean isMarked(String key) {
                return false;
            }
        };
        KafkaEventConsumer consumer = new KafkaEventConsumer(rec -> { }, store);

        consumer.handleRecord(record(9L), ack);

        assertEquals(Duration.ofHours(6), captured[0]);
    }

    @Test
    void failedRecordMustReachTheErrorHandlerAndBeProcessedAgain() {
        Acknowledgment ack = mock(Acknowledgment.class);
        int[] attempts = {0};
        KafkaEventConsumer consumer = new KafkaEventConsumer(rec -> {
            attempts[0]++;
            throw new IllegalStateException("boom");
        }, inMemoryStore());

        // Si el listener se traga el error, el ack del siguiente registro salta este offset.
        assertThrows(IllegalStateException.class, () -> consumer.handleRecord(record(2L), ack));
        assertThrows(IllegalStateException.class, () -> consumer.handleRecord(record(2L), ack));

        assertEquals(2, attempts[0], "la reentrega se vuelve a procesar");
        verify(ack, never()).acknowledge();
    }

    @Test
    void listenerMustBeRegisteredWithAnErrorHandler() {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("kafka", Map.of(
                "kafka.enabled", "true",
                "kafka.bootstrap-servers", "localhost:1", // no hace falta un broker
                "kafka.topic", "accounts.events",
                "kafka.consumer-group", "test")));
            context.registerBean("store", IIdempotencyStore.class, KafkaEventConsumerTest::inMemoryStore);
            context.registerBean("processor", Consumer.class, () -> (Consumer<ConsumerRecord<String, String>>) r -> { });
            context.register(KafkaConfig.class);
            context.refresh();

            assertTrue(context.containsBean("org.springframework.kafka.config.internalKafkaListenerEndpointRegistry"),
                "sin @EnableKafka el @KafkaListener nunca consume");
            var containers = context.getBean(KafkaListenerEndpointRegistry.class).getAllListenerContainers();
            assertEquals(1, containers.size());
            var container = (AbstractMessageListenerContainer<?, ?>) containers.iterator().next();
            assertNotNull(container.getCommonErrorHandler(), "sin handler propio no hay dead letter topic");
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void deadLetterRecordMustGoToDltWithoutExceptionDetails() {
        KafkaTemplate<String, String> template = mock(KafkaTemplate.class);
        ArgumentCaptor<ProducerRecord<String, String>> sent = ArgumentCaptor.forClass(ProducerRecord.class);
        when(template.send(sent.capture())).thenReturn(CompletableFuture.completedFuture(mock(SendResult.class)));

        KafkaConfig.deadLetterRecoverer(template)
            .accept(record(7L), new IllegalStateException("dato sensible"));

        assertEquals("accounts.events.DLT", sent.getValue().topic());
        for (var header : sent.getValue().headers()) {
            assertTrue(!new String(header.value()).contains("dato sensible"), header.key());
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void failedDeadLetterPublishMustNotBeSwallowed() {
        KafkaTemplate<String, String> template = mock(KafkaTemplate.class);
        when(template.send(any(ProducerRecord.class)))
            .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("dlt caido")));

        // Si el recoverer falla, el contenedor no confirma el offset y reentrega.
        assertThrows(RuntimeException.class, () -> KafkaConfig.deadLetterRecoverer(template)
            .accept(record(8L), new IllegalStateException("boom")));
    }
}
