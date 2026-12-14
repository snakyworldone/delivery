package microarch.delivery.core.application.commands;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.assertArg;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import libs.ddd.DomainEventPublisher;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.kernel.Volume;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.domain.model.order.OrderStatus;
import microarch.delivery.core.domain.model.order.events.OrderAssignedDomainEvent;
import microarch.delivery.core.domain.services.DispatchService;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;

class AssignOrderCommandHandlerTest {
  private final OrderRepository orderRepository = mock(OrderRepository.class);
  private final CourierRepository courierRepository = mock(CourierRepository.class);
  private final DomainEventPublisher domainEventPublisher = mock(DomainEventPublisher.class);
  private final AssignOrderCommandHandler handler = new AssignOrderCommandHandlerImpl(
      orderRepository, courierRepository, new DispatchService(), domainEventPublisher);

  @Test
  void shouldAssignOneOrderToNearestAvailableCourierAndSaveBoth() {
    var order = createOrder(5);
    var nearest = Courier.create("Иван", Location.create(5, 4).getValue()).getValue();
    var distant = Courier.create("Пётр", Location.create(1, 1).getValue()).getValue();
    when(orderRepository.findAnyCreated()).thenReturn(Optional.of(order));
    when(courierRepository.findAll()).thenReturn(List.of(distant, nearest));

    var result = handler.handle(AssignOrderCommand.create().getValue());

    assertThat(result.isSuccess()).isTrue();
    assertThat(order.getStatus()).isEqualTo(OrderStatus.ASSIGNED);
    verify(courierRepository).save(nearest);
    verify(courierRepository, never()).save(distant);
    verify(orderRepository).save(order);
    verify(domainEventPublisher).publish(assertArg(aggregates ->
        assertThat(aggregates).singleElement().isSameAs(order)));
    assertThat(order.getDomainEvents()).singleElement()
        .isInstanceOfSatisfying(OrderAssignedDomainEvent.class,
            event -> assertThat(event.getOrderId()).isEqualTo(order.getId()));
    assertThat(nearest.completeOrder(order.getId()).isSuccess()).isTrue();
  }

  @Test
  void shouldDoNothingWhenThereAreNoCreatedOrders() {
    when(orderRepository.findAnyCreated()).thenReturn(Optional.empty());

    var result = handler.handle(AssignOrderCommand.create().getValue());

    assertThat(result.isSuccess()).isTrue();
    verifyNoInteractions(courierRepository, domainEventPublisher);
    verify(orderRepository, never()).save(any());
  }

  @Test
  void shouldFailWithoutSavingWhenThereAreNoCouriers() {
    var order = createOrder(5);
    when(orderRepository.findAnyCreated()).thenReturn(Optional.of(order));
    when(courierRepository.findAll()).thenReturn(List.of());

    var result = handler.handle(AssignOrderCommand.create().getValue());

    assertThat(result.isFailure()).isTrue();
    assertThat(result.getError().getCode()).isEqualTo("dispatch.courier.not.found");
    assertThat(order.getStatus()).isEqualTo(OrderStatus.CREATED);
    verify(orderRepository, never()).save(any());
    verify(courierRepository, never()).save(any());
    verifyNoInteractions(domainEventPublisher);
  }

  @Test
  void shouldFailWithoutSavingWhenNoCourierHasEnoughCapacity() {
    var order = createOrder(21);
    var courier = Courier.create("Иван", Location.create(5, 5).getValue()).getValue();
    when(orderRepository.findAnyCreated()).thenReturn(Optional.of(order));
    when(courierRepository.findAll()).thenReturn(List.of(courier));

    var result = handler.handle(AssignOrderCommand.create().getValue());

    assertThat(result.isFailure()).isTrue();
    assertThat(result.getError().getCode()).isEqualTo("dispatch.courier.not.found");
    assertThat(order.getStatus()).isEqualTo(OrderStatus.CREATED);
    verify(orderRepository, never()).save(any());
    verify(courierRepository, never()).save(any());
    verifyNoInteractions(domainEventPublisher);
  }

  private static Order createOrder(int volume) {
    return Order.create(UUID.randomUUID(), Location.create(5, 5).getValue(),
        Volume.create(volume).getValue()).getValue();
  }
}
