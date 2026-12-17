package microarch.delivery.adapters.in.kafka;

import com.google.protobuf.InvalidProtocolBufferException;
import libs.errs.Error;
import libs.errs.Result;
import microarch.delivery.core.application.commands.CreateOrderCommand;
import microarch.delivery.core.application.commands.CreateOrderCommandHandler;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import queues.basket.events.BasketEventsProto.Address;
import queues.basket.events.BasketEventsProto.BasketConfirmedIntegrationEvent;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class BasketEventsConsumerTest {
    private final CreateOrderCommandHandler handler = mock(CreateOrderCommandHandler.class);
    private final BasketEventsConsumer consumer = new BasketEventsConsumer(handler);

    @Test
    void shouldCreateOrderUsingBasketIdAddressAndVolume() {
        var basketId = UUID.randomUUID();
        var event = confirmedBasket(basketId).build();
        when(handler.handle(any(CreateOrderCommand.class))).thenReturn(Result.success(basketId));

        consumer.listen(event.toByteArray());

        var commandCaptor = ArgumentCaptor.forClass(CreateOrderCommand.class);
        verify(handler).handle(commandCaptor.capture());
        var command = commandCaptor.getValue();
        assertThat(command.getOrderId()).isEqualTo(basketId);
        assertThat(command.getCountry()).isEqualTo("Россия");
        assertThat(command.getCity()).isEqualTo("Москва");
        assertThat(command.getStreet()).isEqualTo("Тверская");
        assertThat(command.getHouse()).isEqualTo("1");
        assertThat(command.getApartment()).isEqualTo("2");
        assertThat(command.getVolume().getValue()).isEqualTo(5_000);
    }

    @Test
    void shouldRejectMalformedProtobuf() {
        byte[] truncatedMessage = { 0x0a };

        assertThatThrownBy(() -> consumer.listen(truncatedMessage)).isInstanceOf(IllegalArgumentException.class)
                .hasCauseInstanceOf(InvalidProtocolBufferException.class);
        verifyNoInteractions(handler);
    }

    @Test
    void shouldRejectInvalidOrderData() {
        var event = confirmedBasket(UUID.randomUUID()).setVolume(0).build();

        assertThatThrownBy(() -> consumer.listen(event.toByteArray())).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("volume");
        verifyNoInteractions(handler);
    }

    @Test
    void shouldPropagateOrderCreationFailure() {
        var event = confirmedBasket(UUID.randomUUID()).build();
        when(handler.handle(any(CreateOrderCommand.class)))
                .thenReturn(Result.failure(Error.of("order.conflict", "Не удалось создать заказ")));

        assertThatThrownBy(() -> consumer.listen(event.toByteArray())).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("order.conflict");
    }

    private BasketConfirmedIntegrationEvent.Builder confirmedBasket(UUID basketId) {
        return BasketConfirmedIntegrationEvent.newBuilder().setBasketId(basketId.toString())
                .setAddress(Address.newBuilder().setCountry("Россия").setCity("Москва").setStreet("Тверская")
                        .setHouse("1").setApartment("2"))
                .setVolume(5_000);
    }
}
