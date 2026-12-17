package microarch.delivery.adapters.in.http;

import microarch.delivery.adapters.in.http.api.GetOrdersApi;
import microarch.delivery.adapters.in.http.model.Location;
import microarch.delivery.adapters.in.http.model.Order;
import microarch.delivery.core.application.queries.GetNotCompletedOrdersQuery;
import microarch.delivery.core.application.queries.GetNotCompletedOrdersQueryHandler;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
public class GetOrdersController implements GetOrdersApi {
    private final GetNotCompletedOrdersQueryHandler getNotCompletedOrdersQueryHandler;

    public GetOrdersController(GetNotCompletedOrdersQueryHandler getNotCompletedOrdersQueryHandler) {
        this.getNotCompletedOrdersQueryHandler = getNotCompletedOrdersQueryHandler;
    }

    @Override
    public ResponseEntity<List<Order>> getOrders() {
        var result = getNotCompletedOrdersQueryHandler.handle(GetNotCompletedOrdersQuery.create().getValueOrThrow());
        if (result.isFailure()) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR);
        }

        var response = result.getValue().stream()
                .map(order -> new Order(
                        order.id(),
                        new Location(order.location().x(), order.location().y())
                ))
                .toList();

        return ResponseEntity.ok(response);
    }
}
