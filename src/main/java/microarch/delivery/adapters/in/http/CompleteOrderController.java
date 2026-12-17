package microarch.delivery.adapters.in.http;

import microarch.delivery.adapters.in.http.api.CompleteOrderApi;
import microarch.delivery.core.application.commands.CompleteOrderCommand;
import microarch.delivery.core.application.commands.CompleteOrderCommandHandler;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RestController
public class CompleteOrderController implements CompleteOrderApi {
    private final CompleteOrderCommandHandler completeOrderCommandHandler;

    public CompleteOrderController(CompleteOrderCommandHandler completeOrderCommandHandler) {
        this.completeOrderCommandHandler = completeOrderCommandHandler;
    }

    @Override
    public ResponseEntity<Void> completeOrder(UUID courierId, UUID orderId) {
        var commandResult = CompleteOrderCommand.create(courierId, orderId);
        if (commandResult.isFailure()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, commandResult.getError().getMessage());
        }

        var result = completeOrderCommandHandler.handle(commandResult.getValue());
        if (result.isFailure()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, result.getError().getMessage());
        }

        return ResponseEntity.ok().build();
    }
}
