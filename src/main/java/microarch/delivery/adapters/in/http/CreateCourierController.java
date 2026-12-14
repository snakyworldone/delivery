package microarch.delivery.adapters.in.http;

import microarch.delivery.adapters.in.http.api.CreateCourierApi;
import microarch.delivery.adapters.in.http.model.CreateCourierResponse;
import microarch.delivery.adapters.in.http.model.NewCourier;
import microarch.delivery.core.application.commands.CreateCourierCommand;
import microarch.delivery.core.application.commands.CreateCourierCommandHandler;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class CreateCourierController implements CreateCourierApi {

    private final CreateCourierCommandHandler createCourierCommandHandler;

    public CreateCourierController(CreateCourierCommandHandler createCourierCommandHandler) {
        this.createCourierCommandHandler = createCourierCommandHandler;
    }

    @Override
    public ResponseEntity<CreateCourierResponse> createCourier(NewCourier newCourier) {
        // Формируем команду
        var createCourierCommandResult = CreateCourierCommand.create(newCourier.getName());

        if (createCourierCommandResult.isFailure())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, createCourierCommandResult.getError().getMessage());

        var command = createCourierCommandResult.getValue();

        // Обрабатываем команду
        var handleCommandResult = this.createCourierCommandHandler.handle(command);
        if (handleCommandResult.isFailure())
            throw new ResponseStatusException(HttpStatus.CONFLICT, handleCommandResult.getError().getMessage());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new CreateCourierResponse(handleCommandResult.getValue()));
    }
}
