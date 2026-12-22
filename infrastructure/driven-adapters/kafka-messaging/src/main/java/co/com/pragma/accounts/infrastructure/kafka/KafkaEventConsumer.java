package co.com.pragma.accounts.infrastructure.kafka;

import co.com.pragma.accounts.ports.accounts.IIdempotencyStore;
import java.time.Duration;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;

/**
 * Consumidor Kafka imperativo (spring-kafka, @KafkaListener) con DEAD LETTER
 * TOPIC (MSG-O-002) e IDEMPOTENCIA (MSG-O-001). Reglas:
 *  - El listener NUNCA se traga un error: la excepcion llega al error handler del
 *    contenedor, que reintenta y luego publica el registro en <topic>.DLT
 *    (ver KafkaConfig). Si se tragara, el ack del siguiente registro saltaria su offset.
 *  - Ack MANUAL solo tras procesamiento exitoso o duplicado (MSG-O-003).
 *  - La clave (topic:partition:offset) se registra SOLO despues de procesar con
 *    exito. Un fallo entre ambos pasos repite el efecto: debe ser idempotente.
 */
@RequiredArgsConstructor
public class KafkaEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(KafkaEventConsumer.class);
    private static final Duration DEDUPE_TTL = Duration.ofHours(6);

    private final Consumer<ConsumerRecord<String, String>> processor;
    private final IIdempotencyStore idempotencyStore;

    @KafkaListener(
        topics = "${kafka.topic}",
        groupId = "${kafka.consumer-group}",
        containerFactory = "kafkaListenerContainerFactory")
    public void onMessage(ConsumerRecord<String, String> record, Acknowledgment ack) {
        handleRecord(record, ack);
    }

    /** Visible para test: idempotencia, proceso y ack manual de un registro. */
    void handleRecord(ConsumerRecord<String, String> record, Acknowledgment ack) {
        String key = "kafka:" + record.topic() + ":" + record.partition() + ":" + record.offset();
        if (idempotencyStore.isMarked(key)) {
            log.info("Registro Kafka duplicado offset={}; se ignora", record.offset());
            ack.acknowledge();
            return;
        }
        processor.accept(record);
        markProcessed(key, record);
        ack.acknowledge(); // ack tras exito (MSG-O-003)
    }

    /** El efecto ya se aplico: si el registro falla, se hace ack igual. */
    private void markProcessed(String key, ConsumerRecord<String, String> record) {
        try {
            idempotencyStore.markIfFirst(key, DEDUPE_TTL);
        } catch (RuntimeException error) {
            log.warn("Registro Kafka offset={} procesado pero no registrado para deduplicacion",
                record.offset(), error);
        }
    }
}
