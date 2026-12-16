package microarch.delivery.core.application.queries;

import java.util.List;
import libs.errs.Error;
import libs.errs.Result;

public interface GetAllCouriersQueryHandler {
  Result<List<GetAllCouriersResponse>, Error> handle(GetAllCouriersQuery query);
}
