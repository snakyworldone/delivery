package microarch.delivery.core.application.commands;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.util.UUID;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.domain.model.order.OrderStatus;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class CreateOrderCommandHandlerTest {
  private final OrderRepository repository = mock(OrderRepository.class);
  private final CreateOrderCommandHandler handler = new CreateOrderCommandHandlerImpl(repository);

  @Test
  void shouldCreateAndSaveOrderWithRandomLocation() {
    var orderId = UUID.randomUUID();
    var command = CreateOrderCommand.create(orderId, "Россия", "Москва", "Тверская", "1", "2", 5)
        .getValue();

    var result = handler.handle(command);

    assertThat(result.isSuccess()).isTrue();
    assertThat(result.getValue()).isEqualTo(orderId);
    var savedOrder = ArgumentCaptor.forClass(Order.class);
    verify(repository).insertIfAbsent(savedOrder.capture());
    var order = savedOrder.getValue();
    assertThat(order.getId()).isEqualTo(orderId);
    assertThat(order.getStatus()).isEqualTo(OrderStatus.CREATED);
    assertThat(order.getVolume().getValue()).isEqualTo(5);
    assertThat(order.getLocation().getX()).isBetween(1, 10);
    assertThat(order.getLocation().getY()).isBetween(1, 10);
  }
}
