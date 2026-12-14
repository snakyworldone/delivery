package microarch.delivery.core.application.commands;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.ports.CourierRepository;
import org.junit.jupiter.api.Test;

class MoveCourierCommandHandlerTest {
  private final CourierRepository repository = mock(CourierRepository.class);
  private final MoveCourierCommandHandler handler = new MoveCourierCommandHandlerImpl(repository);

  @Test
  void shouldMoveAndSaveCourier() {
    var courier = Courier.create("Иван", Location.create(1, 1).getValue()).getValue();
    var destination = Location.create(1, 2).getValue();
    when(repository.findById(courier.getId())).thenReturn(Optional.of(courier));

    var result = handler.handle(MoveCourierCommand.create(courier.getId(), destination).getValue());

    assertThat(result.isSuccess()).isTrue();
    assertThat(courier.getLocation()).isEqualTo(destination);
    verify(repository).save(courier);
  }

  @Test
  void shouldFailWhenCourierDoesNotExist() {
    var courierId = UUID.randomUUID();
    when(repository.findById(courierId)).thenReturn(Optional.empty());

    var result = handler.handle(
        MoveCourierCommand.create(courierId, Location.create(1, 2).getValue()).getValue());

    assertThat(result.isFailure()).isTrue();
    assertThat(result.getError().getCode()).isEqualTo("record.not.found");
    verify(repository, never()).save(any());
  }

  @Test
  void shouldNotSaveOrMoveCourierWhenDestinationIsTooFar() {
    var initialLocation = Location.create(1, 1).getValue();
    var courier = Courier.create("Иван", initialLocation).getValue();
    when(repository.findById(courier.getId())).thenReturn(Optional.of(courier));

    var result = handler.handle(
        MoveCourierCommand.create(courier.getId(), Location.create(3, 3).getValue()).getValue());

    assertThat(result.isFailure()).isTrue();
    assertThat(result.getError().getCode()).isEqualTo("courier.location.too.far");
    assertThat(courier.getLocation()).isEqualTo(initialLocation);
    verify(repository, never()).save(any());
  }
}
