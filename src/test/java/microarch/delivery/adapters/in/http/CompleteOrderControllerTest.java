package microarch.delivery.adapters.in.http;

import libs.errs.Error;
import libs.errs.UnitResult;
import microarch.delivery.core.application.commands.CompleteOrderCommand;
import microarch.delivery.core.application.commands.CompleteOrderCommandHandler;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CompleteOrderControllerTest {
    private final CompleteOrderCommandHandler handler = mock(CompleteOrderCommandHandler.class);
    private final CompleteOrderController controller = new CompleteOrderController(handler);

    @Test
    void shouldReturnOkWhenHandlerSucceeds() {
        // Arrange
        var courierId = UUID.randomUUID();
        var orderId = UUID.randomUUID();
        when(handler.handle(any(CompleteOrderCommand.class))).thenReturn(UnitResult.success());

        // Act
        var response = controller.completeOrder(courierId, orderId);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(handler).handle(any(CompleteOrderCommand.class));
    }

    @Test
    void shouldReturnConflictWhenHandlerFails() {
        // Arrange
        var courierId = UUID.randomUUID();
        var orderId = UUID.randomUUID();
        when(handler.handle(any(CompleteOrderCommand.class)))
                .thenReturn(UnitResult.failure(Error.of("order.conflict", "Не удалось завершить заказ")));

        // Act
        var response = controller.completeOrder(courierId, orderId);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        verify(handler).handle(any(CompleteOrderCommand.class));
    }
}
