package microarch.delivery.core.application.queries;

import java.util.List;
import libs.errs.Error;
import libs.errs.Result;

public interface GetNotCompletedOrdersQueryHandler {
  Result<List<GetNotCompletedOrdersResponse>, Error> handle(GetNotCompletedOrdersQuery query);
}
