package co.com.pragma.accounts.infrastructure.kafka;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Config del adapter Kafka imperativo (spring-kafka). Se activa con
 * kafka.enabled=true. El consumidor publica en <topic>.DLT lo que no logra
 * procesar; ese topico se crea en la infraestructura del broker (MSG-O-002).
 */
@ConfigurationProperties(prefix = "kafka")
public record KafkaProperties(String bootstrapServers, String topic, String consumerGroup) {
}
