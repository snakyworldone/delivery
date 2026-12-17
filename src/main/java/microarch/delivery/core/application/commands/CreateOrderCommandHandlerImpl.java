package microarch.delivery.core.application.commands;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import libs.errs.Error;
import libs.errs.Result;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.ports.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreateOrderCommandHandlerImpl implements CreateOrderCommandHandler {
  private final OrderRepository orderRepository;

  public CreateOrderCommandHandlerImpl(OrderRepository orderRepository) {
    this.orderRepository = orderRepository;
  }

  @Override
  @Transactional
  public Result<UUID, Error> handle(CreateOrderCommand command) {
    var orderId = command.getOrderId();
    if (orderRepository.findById(orderId).isPresent()) {
      return Result.success(orderId);
    }

    var random = ThreadLocalRandom.current();
    var location = Location.create(random.nextInt(1, 11), random.nextInt(1, 11)).getValue();
    var orderResult = Order.create(orderId, location, command.getVolume());
    if (orderResult.isFailure()) {
      return Result.failure(orderResult.getError());
    }
    orderRepository.insertIfAbsent(orderResult.getValue());
    return Result.success(orderId);
  }
}
