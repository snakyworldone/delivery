package microarch.delivery.adapters.in.http;

import microarch.delivery.adapters.in.http.api.GetCouriersApi;
import microarch.delivery.adapters.in.http.model.Courier;
import microarch.delivery.adapters.in.http.model.Location;
import microarch.delivery.core.application.queries.GetAllCouriersQuery;
import microarch.delivery.core.application.queries.GetAllCouriersQueryHandler;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
public class GetCouriersController implements GetCouriersApi {
    private final GetAllCouriersQueryHandler getAllCouriersQueryHandler;

    public GetCouriersController(GetAllCouriersQueryHandler getAllCouriersQueryHandler) {
        this.getAllCouriersQueryHandler = getAllCouriersQueryHandler;
    }

    @Override
    public ResponseEntity<List<Courier>> getCouriers() {
        var result = getAllCouriersQueryHandler.handle(GetAllCouriersQuery.create().getValueOrThrow());
        if (result.isFailure()) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR);
        }

        var response = result.getValue().stream()
                .map(courier -> new Courier(
                        courier.id(),
                        courier.name(),
                        new Location(courier.location().x(), courier.location().y())
                ))
                .toList();

        return ResponseEntity.ok(response);
    }
}
