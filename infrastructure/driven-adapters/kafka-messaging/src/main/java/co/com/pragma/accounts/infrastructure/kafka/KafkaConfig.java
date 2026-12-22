package co.com.pragma.accounts.infrastructure.kafka;

import co.com.pragma.accounts.ports.accounts.IIdempotencyStore;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer.HeaderNames.HeadersToAdd;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Wiring del adapter Kafka imperativo (spring-kafka: productor + consumidor).
 * Solo activo con kafka.enabled=true. El consumidor usa ack MANUAL
 * (commit tras exito) y el productor habilita idempotencia + acks=all.
 * Un registro que sigue fallando tras los reintentos se publica en <topic>.DLT:
 * Kafka no tiene DLQ en el broker, asi que el topico debe crearse en la
 * infraestructura. Si la publicacion falla, el offset no avanza.
 * <p>{@code @EnableKafka} es necesario: el proyecto no usa la autoconfiguracion de
 * Boot para Kafka y sin el, el {@code @KafkaListener} no consume.
 */
@Configuration
@ConditionalOnProperty(prefix = "kafka", name = "enabled", havingValue = "true")
@EnableKafka
@EnableConfigurationProperties(KafkaProperties.class)
public class KafkaConfig {

    private static final String DEAD_LETTER_SUFFIX = ".DLT";
    private static final long RETRY_DELAY_MS = 1_000L;
    private static final long MAX_RETRIES = 3L;

    @Bean
    public ProducerFactory<String, String> producerFactory(KafkaProperties props) {
        Map<String, Object> config = new HashMap<>();
        config.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, props.bootstrapServers());
        config.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        config.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        config.put(ProducerConfig.ACKS_CONFIG, "all");                 // durabilidad
        config.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);    // no duplicar en reintentos
        return new DefaultKafkaProducerFactory<>(config);
    }

    @Bean
    public KafkaTemplate<String, String> kafkaTemplate(ProducerFactory<String, String> pf) {
        return new KafkaTemplate<>(pf);
    }

    @Bean
    public KafkaEventStreamPublisher kafkaEventStreamPublisher(
            KafkaTemplate<String, String> kafkaTemplate, KafkaProperties props) {
        return new KafkaEventStreamPublisher(kafkaTemplate, props.topic());
    }

    @Bean
    public ConsumerFactory<String, String> consumerFactory(KafkaProperties props) {
        Map<String, Object> config = new HashMap<>();
        config.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, props.bootstrapServers());
        config.put(ConsumerConfig.GROUP_ID_CONFIG, props.consumerGroup());
        config.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        config.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        config.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);   // commit manual tras exito
        config.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        return new DefaultKafkaConsumerFactory<>(config);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, String> kafkaListenerContainerFactory(
            ConsumerFactory<String, String> consumerFactory,
            CommonErrorHandler kafkaErrorHandler) {
        ConcurrentKafkaListenerContainerFactory<String, String> factory =
            new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);
        // Ack manual: el offset solo avanza cuando el listener llama acknowledge().
        // IMMEDIATE: requerido para confirmar el offset de un registro enviado al DLT.
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.MANUAL_IMMEDIATE);
        factory.setCommonErrorHandler(kafkaErrorHandler);
        return factory;
    }

    @Bean
    public CommonErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> kafkaTemplate) {
        var handler = new DefaultErrorHandler(
            deadLetterRecoverer(kafkaTemplate), new FixedBackOff(RETRY_DELAY_MS, MAX_RETRIES));
        handler.setCommitRecovered(true);
        return handler;
    }

    /** Visible para test: publica en <topic>.DLT y falla si el broker no confirma. */
    static DeadLetterPublishingRecoverer deadLetterRecoverer(KafkaTemplate<String, String> kafkaTemplate) {
        // particion -1: la elige la clave, el DLT no necesita las mismas particiones.
        var recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate,
            (record, error) -> new TopicPartition(record.topic() + DEAD_LETTER_SUFFIX, -1));
        // El mensaje y la traza de la excepcion pueden arrastrar datos del payload.
        recoverer.excludeHeader(HeadersToAdd.EX_MSG, HeadersToAdd.EX_STACKTRACE);
        return recoverer;
    }

    @Bean
    public KafkaEventConsumer kafkaEventConsumer(
            Consumer<ConsumerRecord<String, String>> processor,
            IIdempotencyStore idempotencyStore) {
        return new KafkaEventConsumer(processor, idempotencyStore);
    }
}
