package org.mahavirtrust.backend.dto;

import java.time.Instant;

/**
 * Safe DTO representation of {@link org.mahavirtrust.backend.entity.WhatsAppMessageLog}
 * for admin delivery log inspection without exposing lazy JPA entity proxies or donor PII.
 */
public record WhatsAppMessageLogResponse(
        Long id,
        Long outboxId,
        Long donationId,
        String wamid,
        String recipientPhone,
        String recipientType,
        String templateName,
        String eventType,
        String status,
        String errorCode,
        String errorMessage,
        Instant sentAt,
        Instant deliveredAt,
        Instant readAt,
        String rawPayload,
        Instant createdAt,
        Instant updatedAt
) {}
