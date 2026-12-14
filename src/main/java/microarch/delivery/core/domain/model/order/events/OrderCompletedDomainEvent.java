package microarch.delivery.core.domain.model.order.events;

import java.util.UUID;
import libs.ddd.DomainEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public final class OrderCompletedDomainEvent extends DomainEvent {
  private final UUID orderId;
}
