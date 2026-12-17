package microarch.delivery.adapters.in.http;

import libs.errs.Error;
import libs.errs.Result;
import microarch.delivery.adapters.in.http.model.Courier;
import microarch.delivery.adapters.in.http.model.Location;
import microarch.delivery.core.application.queries.GetAllCouriersQuery;
import microarch.delivery.core.application.queries.GetAllCouriersQueryHandler;
import microarch.delivery.core.application.queries.GetAllCouriersResponse;
import microarch.delivery.core.application.queries.dto.LocationDto;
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

class GetCouriersControllerTest {
    private final GetAllCouriersQueryHandler handler = mock(GetAllCouriersQueryHandler.class);
    private final GetCouriersController controller = new GetCouriersController(handler);

    @Test
    void shouldReturnCouriersWhenHandlerSucceeds() {
        // Arrange
        var courierId = UUID.randomUUID();
        var courier = new GetAllCouriersResponse(courierId, "Иван", new LocationDto(5, 6));
        when(handler.handle(any(GetAllCouriersQuery.class))).thenReturn(Result.success(List.of(courier)));

        // Act
        var response = controller.getCouriers();

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsExactly(new Courier(courierId, "Иван", new Location(5, 6)));
        verify(handler).handle(any(GetAllCouriersQuery.class));
    }

    @Test
    void shouldReturnServerErrorWhenHandlerFails() {
        // Arrange
        when(handler.handle(any(GetAllCouriersQuery.class)))
                .thenReturn(Result.failure(Error.of("couriers.unavailable", "Не удалось получить курьеров")));

        // Act
        var exception = catchThrowableOfType(controller::getCouriers, ResponseStatusException.class);

        // Assert
        assertThat(exception).isNotNull();
        assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        verify(handler).handle(any(GetAllCouriersQuery.class));
    }
}
