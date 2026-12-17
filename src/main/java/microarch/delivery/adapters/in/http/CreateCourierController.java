package microarch.delivery.adapters.in.http;

import microarch.delivery.adapters.in.http.api.CreateCourierApi;
import microarch.delivery.adapters.in.http.model.CreateCourierResponse;
import microarch.delivery.adapters.in.http.model.NewCourier;
import microarch.delivery.core.application.commands.CreateCourierCommand;
import microarch.delivery.core.application.commands.CreateCourierCommandHandler;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CreateCourierController implements CreateCourierApi {

    private final CreateCourierCommandHandler createCourierCommandHandler;

    public CreateCourierController(CreateCourierCommandHandler createCourierCommandHandler) {
        this.createCourierCommandHandler = createCourierCommandHandler;
    }

    @Override
    public ResponseEntity<CreateCourierResponse> createCourier(NewCourier newCourier) {
        var createCourierCommandResult = CreateCourierCommand.create(newCourier.getName());

        if (createCourierCommandResult.isFailure())
            return ResponseEntity.badRequest().build();

        var command = createCourierCommandResult.getValue();

        var handleCommandResult = this.createCourierCommandHandler.handle(command);
        if (handleCommandResult.isFailure())
            return ResponseEntity.status(HttpStatus.CONFLICT).build();

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new CreateCourierResponse(handleCommandResult.getValue()));
    }
}
