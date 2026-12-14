package microarch.delivery.core.application.commands;

import java.util.UUID;
import libs.errs.Error;
import libs.errs.Result;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.ports.GeoClient;
import microarch.delivery.core.ports.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreateOrderCommandHandlerImpl implements CreateOrderCommandHandler {
  private final OrderRepository orderRepository;
  private final GeoClient geoClient;

  public CreateOrderCommandHandlerImpl(OrderRepository orderRepository, GeoClient geoClient) {
    this.orderRepository = orderRepository;
    this.geoClient = geoClient;
  }

  @Override
  @Transactional
  public Result<UUID, Error> handle(CreateOrderCommand command) {
    var existingOrder = orderRepository.findById(command.getOrderId());
    if (existingOrder.isPresent()) {
      return Result.success(existingOrder.get().getId());
    }

    var location = geoClient.getLocation(command.getStreet());
    var orderResult = Order.create(command.getOrderId(), location, command.getVolume());
    if (orderResult.isFailure()) {
      return Result.failure(orderResult.getError());
    }
    var order = orderResult.getValue();
    orderRepository.save(order);
    return Result.success(order.getId());
  }
}
