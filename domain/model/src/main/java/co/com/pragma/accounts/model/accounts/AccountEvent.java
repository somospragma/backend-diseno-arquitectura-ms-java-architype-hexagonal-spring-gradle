package co.com.pragma.accounts.model.accounts;

import java.time.Instant;

/**
 * Evento del historial de una cuenta (caso tipico de acceso por clave en un
 * store key-value/wide-column como DynamoDB: PK=accountId, SK=timestamp).
 * Tambien es el mensaje de integracion publicado a SQS/SNS/Kafka: se construye
 * en infraestructura a partir de un {@code DomainEvent}.
 */
public record AccountEvent(String accountId, String eventId, String type, Instant occurredAt) {
}
