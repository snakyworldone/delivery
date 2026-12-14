package microarch.delivery.core.application.commands;

import java.util.UUID;
import libs.errs.Error;
import libs.errs.Result;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.ports.CourierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreateCourierCommandHandlerImpl implements CreateCourierCommandHandler {
  private final CourierRepository courierRepository;

  public CreateCourierCommandHandlerImpl(CourierRepository courierRepository) {
    this.courierRepository = courierRepository;
  }

  @Override
  @Transactional
  public Result<UUID, Error> handle(CreateCourierCommand command) {
    var courierResult = Courier.create(command.getName(), Location.create(1, 1).getValue());
    if (courierResult.isFailure()) {
      return Result.failure(courierResult.getError());
    }
    var courier = courierResult.getValue();
    courierRepository.save(courier);
    return Result.success(courier.getId());
  }
}
