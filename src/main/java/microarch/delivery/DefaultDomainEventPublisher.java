package microarch.delivery;

import libs.ddd.Aggregate;
import libs.ddd.DomainEvent;
import libs.ddd.DomainEventPublisher;
import microarch.delivery.core.ports.DomainEventProducer;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;

@Component
public class DefaultDomainEventPublisher implements DomainEventPublisher {
    private final DomainEventProducer producer;

    public DefaultDomainEventPublisher(DomainEventProducer producer) {
        this.producer = producer;
    }

    @Override
    public void publish(Iterable<? extends Aggregate<?>> aggregates) {
        var events = new ArrayList<DomainEvent>();
        for (Aggregate<?> aggregate : aggregates) {
            events.addAll(aggregate.getDomainEvents());
            aggregate.clearDomainEvents();
        }
        if (events.isEmpty()) {
            return;
        }

        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    events.forEach(producer::produce);
                }
            });
            return;
        }
        events.forEach(producer::produce);
    }
}
