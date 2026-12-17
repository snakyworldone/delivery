package microarch.delivery.adapters.in.http;

import libs.errs.Error;
import libs.errs.Result;
import microarch.delivery.adapters.in.http.model.CreateCourierResponse;
import microarch.delivery.adapters.in.http.model.NewCourier;
import microarch.delivery.core.application.commands.CreateCourierCommand;
import microarch.delivery.core.application.commands.CreateCourierCommandHandler;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CreateCourierControllerTest {
    private final CreateCourierCommandHandler handler = mock(CreateCourierCommandHandler.class);
    private final CreateCourierController controller = new CreateCourierController(handler);

    @Test
    void shouldReturnCreatedWithCourierIdWhenHandlerSucceeds() {
        // Arrange
        var courierId = UUID.randomUUID();
        var request = new NewCourier("Иван");
        when(handler.handle(any(CreateCourierCommand.class))).thenReturn(Result.success(courierId));

        // Act
        var response = controller.createCourier(request);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo(new CreateCourierResponse(courierId));
        verify(handler).handle(any(CreateCourierCommand.class));
    }

    @Test
    void shouldReturnConflictWhenHandlerFails() {
        // Arrange
        var request = new NewCourier("Иван");
        when(handler.handle(any(CreateCourierCommand.class)))
                .thenReturn(Result.failure(Error.of("courier.conflict", "Не удалось создать курьера")));

        // Act
        var exception = catchThrowableOfType(() -> controller.createCourier(request), ResponseStatusException.class);

        // Assert
        assertThat(exception).isNotNull();
        assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(exception.getReason()).isEqualTo("Не удалось создать курьера");
        verify(handler).handle(any(CreateCourierCommand.class));
    }
}
