package microarch.delivery.adapters.in.http;

import libs.errs.Error;
import libs.errs.Result;
import microarch.delivery.adapters.in.http.model.Location;
import microarch.delivery.adapters.in.http.model.Order;
import microarch.delivery.core.application.queries.GetNotCompletedOrdersQuery;
import microarch.delivery.core.application.queries.GetNotCompletedOrdersQueryHandler;
import microarch.delivery.core.application.queries.dto.LocationDto;
import microarch.delivery.core.application.queries.GetNotCompletedOrdersResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GetOrdersControllerTest {
    private final GetNotCompletedOrdersQueryHandler handler = mock(GetNotCompletedOrdersQueryHandler.class);
    private final GetOrdersController controller = new GetOrdersController(handler);

    @Test
    void shouldReturnOrdersWhenHandlerSucceeds() {
        // Arrange
        var orderId = UUID.randomUUID();
        var order = new GetNotCompletedOrdersResponse(orderId, new LocationDto(5, 6));
        when(handler.handle(any(GetNotCompletedOrdersQuery.class))).thenReturn(Result.success(List.of(order)));

        // Act
        var response = controller.getOrders();

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsExactly(new Order(orderId, new Location(5, 6)));
        verify(handler).handle(any(GetNotCompletedOrdersQuery.class));
    }

    @Test
    void shouldReturnServerErrorWhenHandlerFails() {
        // Arrange
        when(handler.handle(any(GetNotCompletedOrdersQuery.class)))
                .thenReturn(Result.failure(Error.of("orders.unavailable", "Не удалось получить заказы")));

        // Act
        var exception = catchThrowableOfType(controller::getOrders, ResponseStatusException.class);

        // Assert
        assertThat(exception).isNotNull();
        assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        verify(handler).handle(any(GetNotCompletedOrdersQuery.class));
    }
}
