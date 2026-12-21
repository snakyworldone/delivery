package microarch.delivery.core.domain.model.order.events;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.UUID;
import libs.ddd.DomainEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public final class OrderCompletedDomainEvent extends DomainEvent {
  private final UUID orderId;

  @JsonCreator
  public OrderCompletedDomainEvent(@JsonProperty("eventId") UUID eventId,
      @JsonProperty("occurredOnUtc") Instant occurredOnUtc, @JsonProperty("orderId") UUID orderId) {
    super(eventId, occurredOnUtc);
    this.orderId = orderId;
  }
}
