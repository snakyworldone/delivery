package microarch.delivery.adapters.in.http;

import libs.errs.Error;
import libs.errs.UnitResult;
import microarch.delivery.adapters.in.http.model.Location;
import microarch.delivery.core.application.commands.MoveCourierCommand;
import microarch.delivery.core.application.commands.MoveCourierCommandHandler;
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

class MoveCourierControllerTest {
    private final MoveCourierCommandHandler handler = mock(MoveCourierCommandHandler.class);
    private final MoveCourierController controller = new MoveCourierController(handler);

    @Test
    void shouldReturnOkWhenHandlerSucceeds() {
        // Arrange
        var courierId = UUID.randomUUID();
        var location = new Location(5, 6);
        when(handler.handle(any(MoveCourierCommand.class))).thenReturn(UnitResult.success());

        // Act
        var response = controller.moveCourier(courierId, location);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(handler).handle(any(MoveCourierCommand.class));
    }

    @Test
    void shouldReturnConflictWhenHandlerFails() {
        // Arrange
        var courierId = UUID.randomUUID();
        var location = new Location(5, 6);
        when(handler.handle(any(MoveCourierCommand.class)))
                .thenReturn(UnitResult.failure(Error.of("courier.too.far", "Слишком далеко")));

        // Act
        var exception = catchThrowableOfType(
                () -> controller.moveCourier(courierId, location), ResponseStatusException.class);

        // Assert
        assertThat(exception).isNotNull();
        assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(exception.getReason()).isEqualTo("Слишком далеко");
        verify(handler).handle(any(MoveCourierCommand.class));
    }
}
