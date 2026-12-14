package microarch.delivery.core.application.queries;

import java.util.UUID;
import microarch.delivery.core.application.queries.dto.LocationDto;

public record GetNotCompletedOrdersResponse(UUID id, LocationDto location) {
}
