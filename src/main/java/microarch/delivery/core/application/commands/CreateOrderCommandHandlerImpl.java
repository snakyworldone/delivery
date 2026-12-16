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
    var random = ThreadLocalRandom.current();
    var location = Location.create(random.nextInt(1, 11), random.nextInt(1, 11)).getValue();
    var orderResult = Order.create(command.getOrderId(), location, command.getVolume());
    if (orderResult.isFailure()) {
      return Result.failure(orderResult.getError());
    }
    var order = orderResult.getValue();
    orderRepository.save(order);
    return Result.success(order.getId());
  }
}
