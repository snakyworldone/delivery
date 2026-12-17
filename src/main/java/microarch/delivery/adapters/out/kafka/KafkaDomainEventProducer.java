package microarch.delivery.adapters.out.kafka;

import com.google.protobuf.Message;
import libs.ddd.DomainEvent;
import microarch.delivery.core.domain.model.order.events.OrderAssignedDomainEvent;
import microarch.delivery.core.domain.model.order.events.OrderCompletedDomainEvent;
import microarch.delivery.core.ports.DomainEventProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import queues.order.events.OrderEventsProto;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutionException;

@Component
public class KafkaDomainEventProducer implements DomainEventProducer {
    private final KafkaTemplate<String, byte[]> kafkaTemplate;
    private final String topic;

    public KafkaDomainEventProducer(KafkaTemplate<String, byte[]> kafkaTemplate,
                                   @Value("${app.kafka.order-events-topic}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    @Override
    public void produce(DomainEvent event) {
        var record = switch (event) {
            case OrderAssignedDomainEvent assigned -> {
                var orderId = assigned.getOrderId().toString();
                var message = OrderEventsProto.OrderAssignedIntegrationEvent.newBuilder()
                        .setOrderId(orderId)
                        .build();
                yield toRecord(orderId, message);
            }
            case OrderCompletedDomainEvent completed -> {
                var orderId = completed.getOrderId().toString();
                var message = OrderEventsProto.OrderCompletedIntegrationEvent.newBuilder()
                        .setOrderId(orderId)
                        .build();
                yield toRecord(orderId, message);
            }
            default -> throw new IllegalArgumentException(
                    "Неизвестный тип доменного события: " + event.getClass().getName());
        };

        try {
            kafkaTemplate.send(record).get();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Отправка события заказа в Kafka прервана", ex);
        } catch (ExecutionException ex) {
            throw new IllegalStateException("Не удалось отправить событие заказа в Kafka", ex.getCause());
        }
    }

    private ProducerRecord<String, byte[]> toRecord(String orderId, Message message) {
        var record = new ProducerRecord<>(topic, orderId, message.toByteArray());
        record.headers().add("eventType",
                message.getDescriptorForType().getFullName().getBytes(StandardCharsets.UTF_8));
        return record;
    }
}
