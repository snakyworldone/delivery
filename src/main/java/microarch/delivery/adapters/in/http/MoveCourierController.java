package microarch.delivery.adapters.in.http;

import microarch.delivery.adapters.in.http.api.MoveCourierApi;
import microarch.delivery.adapters.in.http.model.Location;
import microarch.delivery.core.application.commands.MoveCourierCommand;
import microarch.delivery.core.application.commands.MoveCourierCommandHandler;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
public class MoveCourierController implements MoveCourierApi {
    private final MoveCourierCommandHandler moveCourierCommandHandler;

    public MoveCourierController(MoveCourierCommandHandler moveCourierCommandHandler) {
        this.moveCourierCommandHandler = moveCourierCommandHandler;
    }

    @Override
    public ResponseEntity<Void> moveCourier(UUID courierId, Location location) {
        var locationResult = microarch.delivery.core.domain.model.kernel.Location.create(
                location.getX(), location.getY()
        );
        if (locationResult.isFailure()) {
            return ResponseEntity.badRequest().build();
        }

        var commandResult = MoveCourierCommand.create(courierId, locationResult.getValue());
        if (commandResult.isFailure()) {
            return ResponseEntity.badRequest().build();
        }

        var result = moveCourierCommandHandler.handle(commandResult.getValue());
        if (result.isFailure()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }

        return ResponseEntity.ok().build();
    }
}
