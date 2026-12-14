package microarch.delivery.core.application.queries;

import java.util.List;
import libs.errs.Error;
import libs.errs.Result;
import microarch.delivery.core.application.queries.dto.LocationDto;
import microarch.delivery.core.ports.CourierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetAllCouriersQueryHandlerImpl implements GetAllCouriersQueryHandler {
  private final CourierRepository courierRepository;

  public GetAllCouriersQueryHandlerImpl(CourierRepository courierRepository) {
    this.courierRepository = courierRepository;
  }

  @Override
  @Transactional(readOnly = true)
  public Result<List<GetAllCouriersResponse>, Error> handle(GetAllCouriersQuery query) {
    var response = courierRepository.findAll().stream()
        .map(courier -> new GetAllCouriersResponse(courier.getId(), courier.getName(),
            new LocationDto(courier.getLocation().getX(), courier.getLocation().getY())))
        .toList();
    return Result.success(response);
  }
}
