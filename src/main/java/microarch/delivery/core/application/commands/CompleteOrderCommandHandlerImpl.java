package microarch.delivery.core.application.commands;

import java.util.List;
import libs.ddd.DomainEventPublisher;
import libs.errs.Error;
import libs.errs.GeneralErrors;
import libs.errs.UnitResult;
import microarch.delivery.core.domain.model.order.OrderStatus;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CompleteOrderCommandHandlerImpl implements CompleteOrderCommandHandler {
  private final CourierRepository courierRepository;
  private final OrderRepository orderRepository;
  private final DomainEventPublisher domainEventPublisher;

  public CompleteOrderCommandHandlerImpl(CourierRepository courierRepository,
      OrderRepository orderRepository, DomainEventPublisher domainEventPublisher) {
    this.courierRepository = courierRepository;
    this.orderRepository = orderRepository;
    this.domainEventPublisher = domainEventPublisher;
  }

  @Override
  @Transactional
  public UnitResult<Error> handle(CompleteOrderCommand command) {
    var courierOptional = courierRepository.findById(command.getCourierId());
    if (courierOptional.isEmpty()) {
      return UnitResult.failure(GeneralErrors.notFound("courier", command.getCourierId()));
    }
    var orderOptional = orderRepository.findById(command.getOrderId());
    if (orderOptional.isEmpty()) {
      return UnitResult.failure(GeneralErrors.notFound("order", command.getOrderId()));
    }
    var order = orderOptional.get();
    if (order.getStatus() != OrderStatus.ASSIGNED) {
      return UnitResult.failure(Error.of("order.status.invalid.transition",
          "Cannot change order status from " + order.getStatus() + " to " + OrderStatus.COMPLETED + "."));
    }
    var courier = courierOptional.get();
    var completeResult = courier.completeOrder(command.getOrderId());
    if (completeResult.isFailure()) {
      return completeResult;
    }
    var statusResult = order.changeStatus(OrderStatus.COMPLETED);
    if (statusResult.isFailure()) {
      return statusResult;
    }
    courierRepository.save(courier);
    orderRepository.save(order);
    domainEventPublisher.publish(List.of(order));
    return UnitResult.success();
  }
}
