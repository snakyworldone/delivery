package libs.ddd;

import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
public abstract class DomainEvent {
    private final UUID eventId;
    private final Instant occurredOnUtc;

    protected DomainEvent() {
        this(UUID.randomUUID(), Instant.now());
    }

    protected DomainEvent(UUID eventId, Instant occurredOnUtc) {
        this.eventId = eventId;
        this.occurredOnUtc = occurredOnUtc;
    }
}
