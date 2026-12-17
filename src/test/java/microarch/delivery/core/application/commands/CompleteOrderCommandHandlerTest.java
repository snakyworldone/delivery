package microarch.delivery.core.application.commands;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.assertArg;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import libs.ddd.DomainEventPublisher;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.kernel.Volume;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.domain.model.order.OrderStatus;
import microarch.delivery.core.domain.model.order.events.OrderCompletedDomainEvent;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class CompleteOrderCommandHandlerTest {
  private final OrderRepository orderRepository = mock(OrderRepository.class);
  private final CourierRepository courierRepository = mock(CourierRepository.class);
  private final DomainEventPublisher domainEventPublisher = mock(DomainEventPublisher.class);
  private final CompleteOrderCommandHandler handler = new CompleteOrderCommandHandlerImpl(
      courierRepository, orderRepository, domainEventPublisher);

  @Test
  void shouldCompleteOrderAndAssignmentAndSaveBoth() {
    var order = createOrder();
    var courier = createCourier(5, 4);
    courier.takeOrder(order).getOrElseThrow();
    order.changeStatus(OrderStatus.ASSIGNED).getOrElseThrow();
    order.clearDomainEvents();
    givenStored(courier, order);

    var result = handler.handle(CompleteOrderCommand.create(courier.getId(), order.getId()).getValue());

    assertThat(result.isSuccess()).isTrue();
    assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
    assertThat(courier.canTakeOrder(createOrder())).isTrue();
    verify(courierRepository).save(courier);
    verify(orderRepository).save(order);
    verify(domainEventPublisher).publish(assertArg(aggregates ->
        assertThat(aggregates).singleElement().isSameAs(order)));
    assertThat(order.getDomainEvents()).singleElement()
        .isInstanceOfSatisfying(OrderCompletedDomainEvent.class,
            event -> assertThat(event.getOrderId()).isEqualTo(order.getId()));
    assertThat(courier.completeOrder(order.getId()).getError().getCode())
        .isEqualTo("assignment.completed");
  }

  @Test
  void shouldFailWhenCourierDoesNotExist() {
    var courierId = UUID.randomUUID();
    when(courierRepository.findById(courierId)).thenReturn(Optional.empty());

    var result = handler.handle(CompleteOrderCommand.create(courierId, UUID.randomUUID()).getValue());

    assertThat(result.isFailure()).isTrue();
    assertThat(result.getError().getCode()).isEqualTo("record.not.found");
    verifyNoInteractions(orderRepository, domainEventPublisher);
    verify(courierRepository, never()).save(any());
  }

  @Test
  void shouldFailWhenOrderDoesNotExist() {
    var courier = createCourier(5, 5);
    var orderId = UUID.randomUUID();
    when(courierRepository.findById(courier.getId())).thenReturn(Optional.of(courier));
    when(orderRepository.findById(orderId)).thenReturn(Optional.empty());

    var result = handler.handle(CompleteOrderCommand.create(courier.getId(), orderId).getValue());

    assertThat(result.isFailure()).isTrue();
    assertThat(result.getError().getCode()).isEqualTo("record.not.found");
    verifyNothingSaved();
  }

  @Test
  void shouldRejectOrderAssignedToAnotherCourier() {
    var order = createOrder();
    var courier = createCourier(5, 5);
    var assignedCourier = createCourier(5, 5);
    assignedCourier.takeOrder(order).getOrElseThrow();
    order.changeStatus(OrderStatus.ASSIGNED).getOrElseThrow();
    givenStored(courier, order);

    var result = handler.handle(CompleteOrderCommand.create(courier.getId(), order.getId()).getValue());

    assertThat(result.isFailure()).isTrue();
    assertThat(result.getError().getCode()).isEqualTo("record.not.found");
    assertThat(order.getStatus()).isEqualTo(OrderStatus.ASSIGNED);
    assertThat(assignedCourier.canTakeOrder(createOrder())).isFalse();
    verifyNothingSaved();
  }

  @Test
  void shouldNotChangeOrderOrAssignmentWhenCourierIsTooFar() {
    var order = createOrder();
    var courier = createCourier(1, 1);
    courier.takeOrder(order).getOrElseThrow();
    order.changeStatus(OrderStatus.ASSIGNED).getOrElseThrow();
    order.clearDomainEvents();
    givenStored(courier, order);

    var result = handler.handle(CompleteOrderCommand.create(courier.getId(), order.getId()).getValue());

    assertThat(result.isFailure()).isTrue();
    assertThat(result.getError().getCode()).isEqualTo("assignment.courier.faraway");
    assertThat(order.getStatus()).isEqualTo(OrderStatus.ASSIGNED);
    assertThat(courier.canTakeOrder(createOrder())).isFalse();
    assertThat(order.getDomainEvents()).isEmpty();
    verifyNothingSaved();
  }

  @ParameterizedTest
  @EnumSource(value = OrderStatus.class, names = {"CREATED", "COMPLETED"})
  void shouldNotCompleteAssignmentWhenOrderStatusIsInvalid(OrderStatus status) {
    var order = createOrder();
    var courier = createCourier(5, 5);
    courier.takeOrder(order).getOrElseThrow();
    if (status == OrderStatus.COMPLETED) {
      order.changeStatus(OrderStatus.ASSIGNED).getOrElseThrow();
      order.changeStatus(OrderStatus.COMPLETED).getOrElseThrow();
    }
    givenStored(courier, order);

    var result = handler.handle(CompleteOrderCommand.create(courier.getId(), order.getId()).getValue());

    assertThat(result.isFailure()).isTrue();
    assertThat(result.getError().getCode()).isEqualTo("order.status.invalid.transition");
    assertThat(order.getStatus()).isEqualTo(status);
    assertThat(courier.canTakeOrder(createOrder())).isFalse();
    verifyNothingSaved();
  }

  @Test
  void shouldRejectRepeatedCompletionWithoutSavingAgain() {
    var order = createOrder();
    var courier = createCourier(5, 5);
    courier.takeOrder(order).getOrElseThrow();
    courier.completeOrder(order.getId()).getOrElseThrow();
    order.changeStatus(OrderStatus.ASSIGNED).getOrElseThrow();
    order.changeStatus(OrderStatus.COMPLETED).getOrElseThrow();
    givenStored(courier, order);

    var result = handler.handle(CompleteOrderCommand.create(courier.getId(), order.getId()).getValue());

    assertThat(result.isFailure()).isTrue();
    assertThat(result.getError().getCode()).isEqualTo("order.status.invalid.transition");
    verifyNothingSaved();
  }

  private void givenStored(Courier courier, Order order) {
    when(courierRepository.findById(courier.getId())).thenReturn(Optional.of(courier));
    when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
  }

  private void verifyNothingSaved() {
    verify(courierRepository, never()).save(any());
    verify(orderRepository, never()).save(any());
    verifyNoInteractions(domainEventPublisher);
  }

  private static Courier createCourier(int coordinateX, int coordinateY) {
    return Courier.create("Иван", Location.create(coordinateX, coordinateY).getValue()).getValue();
  }

  private static Order createOrder() {
    return Order.create(UUID.randomUUID(), Location.create(5, 5).getValue(),
        Volume.create(20).getValue()).getValue();
  }
}
