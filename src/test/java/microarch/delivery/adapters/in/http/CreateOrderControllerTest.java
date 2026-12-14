package microarch.delivery.adapters.in.http;

import libs.errs.Error;
import libs.errs.Result;
import microarch.delivery.adapters.in.http.model.Address;
import microarch.delivery.adapters.in.http.model.CreateOrderResponse;
import microarch.delivery.adapters.in.http.model.NewOrder;
import microarch.delivery.core.application.commands.CreateOrderCommand;
import microarch.delivery.core.application.commands.CreateOrderCommandHandler;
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

class CreateOrderControllerTest {
    private final CreateOrderCommandHandler handler = mock(CreateOrderCommandHandler.class);
    private final CreateOrderController controller = new CreateOrderController(handler);

    @Test
    void shouldReturnCreatedWithOrderIdWhenHandlerSucceeds() {
        // Arrange
        var orderId = UUID.randomUUID();
        var address = new Address("Россия", "Москва", "Тверская", "1", "2");
        var request = new NewOrder(orderId, address, 5_000);
        when(handler.handle(any(CreateOrderCommand.class))).thenReturn(Result.success(orderId));

        // Act
        var response = controller.createOrder(request);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo(new CreateOrderResponse(orderId));
        verify(handler).handle(any(CreateOrderCommand.class));
    }

    @Test
    void shouldReturnConflictWhenHandlerFails() {
        // Arrange
        var address = new Address("Россия", "Москва", "Тверская", "1", "2");
        var request = new NewOrder(UUID.randomUUID(), address, 5_000);
        when(handler.handle(any(CreateOrderCommand.class)))
                .thenReturn(Result.failure(Error.of("order.conflict", "Не удалось создать заказ")));

        // Act
        var exception = catchThrowableOfType(() -> controller.createOrder(request), ResponseStatusException.class);

        // Assert
        assertThat(exception).isNotNull();
        assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(exception.getReason()).isEqualTo("Не удалось создать заказ");
        verify(handler).handle(any(CreateOrderCommand.class));
    }
}
