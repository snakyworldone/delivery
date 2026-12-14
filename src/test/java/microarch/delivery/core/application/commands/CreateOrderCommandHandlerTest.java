package microarch.delivery.core.application.commands;

import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.kernel.Volume;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.domain.model.order.OrderStatus;
import microarch.delivery.core.ports.GeoClient;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

public class CreateOrderCommandHandlerTest {
    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final GeoClient geoClient = mock(GeoClient.class);

    @Test
    void CreateOrderCommandHandler_ShouldBeSuccess_WhenParamsAreCorrect() {
        // Arrange
        UUID basketId = UUID.randomUUID();
        int volume = 10000;
        String country = "Россия";
        String city = "Москва";
        String street = "Тверская";
        String house = "1";
        String apartment = "2";
        var location = Location.create(2, 7).getValue();

        when(orderRepository.findById(basketId)).thenReturn(Optional.empty());
        when(geoClient.getLocation(street)).thenReturn(location);
        var handler = new CreateOrderCommandHandlerImpl(orderRepository, geoClient);
        var command = CreateOrderCommand.create(basketId, country, city, street, house, apartment, volume).getValue();

        // Act
        var result = handler.handle(command);

        // Assert
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getValue()).isEqualTo(basketId);
        verify(geoClient).getLocation(street);
        verify(orderRepository).save(
                argThat(order -> order != null && order.getId().equals(basketId)
                        && order.getStatus() == OrderStatus.CREATED
                        && order.getLocation().equals(location)
                        && order.getVolume().getValue() == volume)
        );
    }

    @Test
    void CreateOrderCommandHandler_ShouldReturnExistingOrder_WithoutCallingGeo() {
        var orderId = UUID.randomUUID();
        var order = Order.create(orderId, Location.create(3, 4).getValue(),
                Volume.create(100).getValue()).getValue();
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        var handler = new CreateOrderCommandHandlerImpl(orderRepository, geoClient);
        var command = CreateOrderCommand.create(orderId, "Россия", "Москва",
                "Айтишная", "1", "2", 100).getValue();

        var result = handler.handle(command);

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getValue()).isEqualTo(orderId);
        verifyNoInteractions(geoClient);
        verify(orderRepository, never()).save(any());
    }

    @Test
    void CreateOrderCommandHandler_ShouldNotSaveOrder_WhenGeoFails() {
        var orderId = UUID.randomUUID();
        var failure = new IllegalStateException("Geo недоступен");
        when(orderRepository.findById(orderId)).thenReturn(Optional.empty());
        when(geoClient.getLocation("Айтишная")).thenThrow(failure);
        var handler = new CreateOrderCommandHandlerImpl(orderRepository, geoClient);
        var command = CreateOrderCommand.create(orderId, "Россия", "Москва",
                "Айтишная", "1", "2", 100).getValue();

        assertThatThrownBy(() -> handler.handle(command)).isSameAs(failure);
        verify(orderRepository, never()).save(any());
    }
}
