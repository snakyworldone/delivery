package microarch.delivery.core.application.commands;

import java.util.List;
import libs.ddd.DomainEventPublisher;
import libs.errs.Error;
import libs.errs.UnitResult;
import microarch.delivery.core.domain.services.DispatchService;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AssignOrderCommandHandlerImpl implements AssignOrderCommandHandler {
  private final OrderRepository orderRepository;
  private final CourierRepository courierRepository;
  private final DispatchService dispatchService;
  private final DomainEventPublisher domainEventPublisher;

  public AssignOrderCommandHandlerImpl(OrderRepository orderRepository,
      CourierRepository courierRepository, DispatchService dispatchService,
      DomainEventPublisher domainEventPublisher) {
    this.orderRepository = orderRepository;
    this.courierRepository = courierRepository;
    this.dispatchService = dispatchService;
    this.domainEventPublisher = domainEventPublisher;
  }

  @Override
  @Transactional
  public UnitResult<Error> handle(AssignOrderCommand command) {
    var orderOptional = orderRepository.findAnyCreated();
    if (orderOptional.isEmpty()) {
      return UnitResult.success();
    }
    var order = orderOptional.get();
    var dispatchResult = dispatchService.dispatch(order, courierRepository.findAll());
    if (dispatchResult.isFailure()) {
      return UnitResult.failure(dispatchResult.getError());
    }
    courierRepository.save(dispatchResult.getValue());
    orderRepository.save(order);
    domainEventPublisher.publish(List.of(order));
    return UnitResult.success();
  }
}
