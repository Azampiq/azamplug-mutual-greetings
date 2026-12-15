package dev.azamplug.mutualgreetings;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequestRegistryTest {
    private static final Instant NOW = Instant.parse("2026-01-01T12:00:00Z");
    private static final UUID SENDER = UUID.randomUUID();
    private static final UUID TARGET = UUID.randomUUID();

    @Test
    void onlyRecipientCanAcceptAndAcceptanceRemovesRequest() {
        RequestRegistry registry = new RequestRegistry(Duration.ofSeconds(30));
        assertEquals(RequestRegistry.CreateStatus.CREATED, registry.create(SENDER, TARGET, NOW));
        assertEquals(RequestRegistry.DecisionStatus.NOT_RECIPIENT,
                registry.accept(SENDER, NOW).status());

        RequestRegistry.Decision accepted = registry.accept(TARGET, NOW);
        assertEquals(RequestRegistry.DecisionStatus.ACCEPTED, accepted.status());
        assertEquals(SENDER, accepted.request().senderId());
        assertTrue(registry.findFor(SENDER, NOW).isEmpty());
    }

    @Test
    void eachParticipantCanHaveOnlyOnePendingRequest() {
        RequestRegistry registry = new RequestRegistry(Duration.ofSeconds(30));
        UUID anotherPlayer = UUID.randomUUID();

        assertEquals(RequestRegistry.CreateStatus.CREATED, registry.create(SENDER, TARGET, NOW));
        assertEquals(RequestRegistry.CreateStatus.PARTICIPANT_BUSY,
                registry.create(anotherPlayer, TARGET, NOW));
        assertEquals(RequestRegistry.CreateStatus.PARTICIPANT_BUSY,
                registry.create(SENDER, anotherPlayer, NOW));
    }

    @Test
    void expiredRequestsAreRemovedAndCannotBeAccepted() {
        RequestRegistry registry = new RequestRegistry(Duration.ofSeconds(30));
        registry.create(SENDER, TARGET, NOW);

        assertEquals(1, registry.expire(NOW.plusSeconds(30)).size());
        assertEquals(RequestRegistry.DecisionStatus.NO_PENDING_REQUEST,
                registry.accept(TARGET, NOW.plusSeconds(30)).status());
        assertFalse(registry.findFor(SENDER, NOW.plusSeconds(30)).isPresent());
    }

    @Test
    void denialRemovesRequestWithoutAcceptingIt() {
        RequestRegistry registry = new RequestRegistry(Duration.ofSeconds(30));
        registry.create(SENDER, TARGET, NOW);

        assertEquals(RequestRegistry.DecisionStatus.DENIED, registry.deny(TARGET, NOW).status());
        assertTrue(registry.findFor(SENDER, NOW).isEmpty());
    }
}
