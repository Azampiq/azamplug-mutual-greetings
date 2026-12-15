package dev.azamplug.mutualgreetings;

import java.time.Instant;
import java.util.UUID;

public record PendingRequest(UUID senderId, UUID targetId, Instant createdAt, Instant expiresAt) {
}
