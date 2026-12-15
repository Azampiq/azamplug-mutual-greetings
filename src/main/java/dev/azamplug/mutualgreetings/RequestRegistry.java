package dev.azamplug.mutualgreetings;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class RequestRegistry {
    private final Duration timeout;
    private final Map<UUID, PendingRequest> requestsByParticipant = new HashMap<>();

    public RequestRegistry(Duration timeout) {
        if (timeout.isNegative() || timeout.isZero()) {
            throw new IllegalArgumentException("timeout must be positive");
        }
        this.timeout = timeout;
    }

    public CreateStatus create(UUID senderId, UUID targetId, Instant now) {
        expire(now);
        if (requestsByParticipant.containsKey(senderId) || requestsByParticipant.containsKey(targetId)) {
            return CreateStatus.PARTICIPANT_BUSY;
        }

        PendingRequest request = new PendingRequest(senderId, targetId, now, now.plus(timeout));
        requestsByParticipant.put(senderId, request);
        requestsByParticipant.put(targetId, request);
        return CreateStatus.CREATED;
    }

    public Optional<PendingRequest> findFor(UUID participantId, Instant now) {
        expire(now);
        return Optional.ofNullable(requestsByParticipant.get(participantId));
    }

    public Decision accept(UUID participantId, Instant now) {
        return resolve(participantId, now, true);
    }

    public Decision deny(UUID participantId, Instant now) {
        return resolve(participantId, now, false);
    }

    public Optional<PendingRequest> cancelFor(UUID participantId) {
        PendingRequest request = requestsByParticipant.get(participantId);
        if (request != null) {
            remove(request);
        }
        return Optional.ofNullable(request);
    }

    public List<PendingRequest> expire(Instant now) {
        List<PendingRequest> expired = new ArrayList<>();
        for (PendingRequest request : new LinkedHashSet<>(requestsByParticipant.values())) {
            if (!now.isBefore(request.expiresAt())) {
                remove(request);
                expired.add(request);
            }
        }
        return List.copyOf(expired);
    }

    private Decision resolve(UUID participantId, Instant now, boolean accepted) {
        expire(now);
        PendingRequest request = requestsByParticipant.get(participantId);
        if (request == null) {
            return new Decision(DecisionStatus.NO_PENDING_REQUEST, null);
        }
        if (!request.targetId().equals(participantId)) {
            return new Decision(DecisionStatus.NOT_RECIPIENT, request);
        }

        remove(request);
        return new Decision(accepted ? DecisionStatus.ACCEPTED : DecisionStatus.DENIED, request);
    }

    private void remove(PendingRequest request) {
        requestsByParticipant.remove(request.senderId(), request);
        requestsByParticipant.remove(request.targetId(), request);
    }

    public enum CreateStatus {
        CREATED,
        PARTICIPANT_BUSY
    }

    public enum DecisionStatus {
        ACCEPTED,
        DENIED,
        NO_PENDING_REQUEST,
        NOT_RECIPIENT
    }

    public record Decision(DecisionStatus status, PendingRequest request) {
    }
}
