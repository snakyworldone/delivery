package microarch.delivery.core.application.queries;

import java.util.List;
import libs.errs.Error;
import libs.errs.Result;
import microarch.delivery.core.application.queries.dto.LocationDto;
import microarch.delivery.core.ports.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetNotCompletedOrdersQueryHandlerImpl implements GetNotCompletedOrdersQueryHandler {
  private final OrderRepository orderRepository;

  public GetNotCompletedOrdersQueryHandlerImpl(OrderRepository orderRepository) {
    this.orderRepository = orderRepository;
  }

  @Override
  @Transactional(readOnly = true)
  public Result<List<GetNotCompletedOrdersResponse>, Error> handle(GetNotCompletedOrdersQuery query) {
    var response = orderRepository.findAllNotCompleted().stream()
        .map(order -> new GetNotCompletedOrdersResponse(order.getId(),
            new LocationDto(order.getLocation().getX(), order.getLocation().getY())))
        .toList();
    return Result.success(response);
  }
}
