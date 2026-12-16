package microarch.delivery.core.application.commands;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.ports.CourierRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class CreateCourierCommandHandlerTest {
  private final CourierRepository repository = mock(CourierRepository.class);
  private final CreateCourierCommandHandler handler = new CreateCourierCommandHandlerImpl(repository);

  @Test
  void shouldCreateAndSaveCourierAtInitialLocation() {
    var command = CreateCourierCommand.create("Иван").getValue();

    var result = handler.handle(command);

    assertThat(result.isSuccess()).isTrue();
    var savedCourier = ArgumentCaptor.forClass(Courier.class);
    verify(repository).save(savedCourier.capture());
    var courier = savedCourier.getValue();
    assertThat(result.getValue()).isEqualTo(courier.getId());
    assertThat(courier.getName()).isEqualTo("Иван");
    assertThat(courier.getLocation()).isEqualTo(Location.create(1, 1).getValue());
    assertThat(courier.getMaxVolume().getValue()).isEqualTo(20);
  }
}
