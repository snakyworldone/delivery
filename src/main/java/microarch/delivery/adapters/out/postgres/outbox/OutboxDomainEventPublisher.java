package microarch.delivery.adapters.out.postgres.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import libs.ddd.Aggregate;
import libs.ddd.DomainEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Primary
@Repository
@RequiredArgsConstructor
public class OutboxDomainEventPublisher implements DomainEventPublisher {
  private final OutboxJpaRepository repository;
  private final ObjectMapper objectMapper;

  @Override
  @Transactional
  public void publish(Iterable<? extends Aggregate<?>> aggregates) {
    for (var aggregate : aggregates) {
      for (var event : aggregate.getDomainEvents()) {
        try {
          var payload = objectMapper.writeValueAsString(event);
          repository.save(new OutboxMessage(event.getEventId(), event.getClass().getName(),
              aggregate.getId().toString(), aggregate.getClass().getSimpleName(), payload,
              event.getOccurredOnUtc()));
        } catch (JsonProcessingException ex) {
          throw new IllegalStateException("Не удалось сериализовать событие для outbox", ex);
        }
      }
      aggregate.clearDomainEvents();
    }
  }
}
