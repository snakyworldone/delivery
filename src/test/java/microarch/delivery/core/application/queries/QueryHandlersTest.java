package microarch.delivery.core.application.queries;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;
import microarch.delivery.core.application.queries.dto.LocationDto;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.kernel.Volume;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.domain.model.order.OrderStatus;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;

class QueryHandlersTest {
  private final CourierRepository courierRepository = mock(CourierRepository.class);
  private final OrderRepository orderRepository = mock(OrderRepository.class);

  @Test
  void shouldReturnAllCouriersAsDtos() {
    var first = Courier.create("Иван", Location.create(1, 2).getValue()).getValue();
    var second = Courier.create("Пётр", Location.create(3, 4).getValue()).getValue();
    when(courierRepository.findAll()).thenReturn(List.of(first, second));
    var handler = new GetAllCouriersQueryHandlerImpl(courierRepository);

    var result = handler.handle(GetAllCouriersQuery.create().getValue());

    assertThat(result.isSuccess()).isTrue();
    assertThat(result.getValue()).containsExactly(
        new GetAllCouriersResponse(first.getId(), "Иван", new LocationDto(1, 2)),
        new GetAllCouriersResponse(second.getId(), "Пётр", new LocationDto(3, 4)));
    verify(courierRepository).findAll();
    verifyNoMoreInteractions(courierRepository);
  }

  @Test
  void shouldReturnEmptyListWhenThereAreNoCouriers() {
    when(courierRepository.findAll()).thenReturn(List.of());
    var handler = new GetAllCouriersQueryHandlerImpl(courierRepository);

    var result = handler.handle(GetAllCouriersQuery.create().getValue());

    assertThat(result.isSuccess()).isTrue();
    assertThat(result.getValue()).isEmpty();
  }

  @Test
  void shouldReturnNotCompletedOrdersAsDtos() {
    var created = Order.create(UUID.randomUUID(), Location.create(1, 2).getValue(),
        Volume.create(5).getValue()).getValue();
    var assigned = Order.create(UUID.randomUUID(), Location.create(3, 4).getValue(),
        Volume.create(5).getValue()).getValue();
    assigned.changeStatus(OrderStatus.ASSIGNED).getOrElseThrow();
    when(orderRepository.findAllNotCompleted()).thenReturn(List.of(created, assigned));
    var handler = new GetNotCompletedOrdersQueryHandlerImpl(orderRepository);

    var result = handler.handle(GetNotCompletedOrdersQuery.create().getValue());

    assertThat(result.isSuccess()).isTrue();
    assertThat(result.getValue()).containsExactly(
        new GetNotCompletedOrdersResponse(created.getId(), new LocationDto(1, 2)),
        new GetNotCompletedOrdersResponse(assigned.getId(), new LocationDto(3, 4)));
    verify(orderRepository).findAllNotCompleted();
    verifyNoMoreInteractions(orderRepository);
  }

  @Test
  void shouldReturnEmptyListWhenThereAreNoNotCompletedOrders() {
    when(orderRepository.findAllNotCompleted()).thenReturn(List.of());
    var handler = new GetNotCompletedOrdersQueryHandlerImpl(orderRepository);

    var result = handler.handle(GetNotCompletedOrdersQuery.create().getValue());

    assertThat(result.isSuccess()).isTrue();
    assertThat(result.getValue()).isEmpty();
  }
}
