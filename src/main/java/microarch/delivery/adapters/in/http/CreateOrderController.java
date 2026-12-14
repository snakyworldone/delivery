package microarch.delivery.adapters.in.http;

import microarch.delivery.adapters.in.http.api.CreateOrderApi;
import microarch.delivery.adapters.in.http.model.CreateOrderResponse;
import microarch.delivery.adapters.in.http.model.NewOrder;
import microarch.delivery.core.application.commands.CreateOrderCommand;
import microarch.delivery.core.application.commands.CreateOrderCommandHandler;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class CreateOrderController implements CreateOrderApi {
    private final CreateOrderCommandHandler createOrderCommandHandler;

    public CreateOrderController(CreateOrderCommandHandler createOrderCommandHandler) {
        this.createOrderCommandHandler = createOrderCommandHandler;
    }

    @Override
    public ResponseEntity<CreateOrderResponse> createOrder(NewOrder newOrder) {
        var address = newOrder.getAddress();
        var commandResult = CreateOrderCommand.create(
                newOrder.getId(),
                address.getCountry(),
                address.getCity(),
                address.getStreet(),
                address.getHouse(),
                address.getApartment(),
                newOrder.getVolume()
        );
        if (commandResult.isFailure()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, commandResult.getError().getMessage());
        }

        var result = createOrderCommandHandler.handle(commandResult.getValue());
        if (result.isFailure()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, result.getError().getMessage());
        }

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new CreateOrderResponse(result.getValue()));
    }
}
