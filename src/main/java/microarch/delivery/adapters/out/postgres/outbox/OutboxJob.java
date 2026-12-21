package microarch.delivery.adapters.out.postgres.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import libs.ddd.DomainEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import microarch.delivery.core.ports.DomainEventProducer;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxJob {
  private final DomainEventProducer producer;
  private final OutboxJpaRepository repository;
  private final ObjectMapper objectMapper;

  @Scheduled(fixedDelayString = "${app.outbox.poll-interval:1000}",
      initialDelayString = "${app.outbox.poll-interval:1000}")
  @Transactional
  public void run() {
    for (var message : repository.lockPendingBatch()) {
      try {
        var eventClass = Class.forName(message.getEventType(), false, DomainEvent.class.getClassLoader())
            .asSubclass(DomainEvent.class);
        var event = objectMapper.readValue(message.getPayload(), eventClass);
        producer.produce(event);
        message.markAsProcessed();
      } catch (ClassNotFoundException | JsonProcessingException | RuntimeException ex) {
        log.error("Не удалось опубликовать сообщение outbox {}", message.getId(), ex);
        if (Thread.currentThread().isInterrupted()) {
          return;
        }
      }
    }
  }
}
