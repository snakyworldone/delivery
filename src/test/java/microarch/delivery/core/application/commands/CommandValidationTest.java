package microarch.delivery.core.application.commands;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import microarch.delivery.core.domain.model.kernel.Location;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class CommandValidationTest {
  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {" ", "\t"})
  void shouldRejectMissingCourierName(String name) {
    assertThat(CreateCourierCommand.create(name).isFailure()).isTrue();
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {" "})
  void shouldRejectEachMissingAddressPart(String value) {
    var orderId = UUID.randomUUID();

    assertThat(CreateOrderCommand.create(orderId, value, "Москва", "Тверская", "1", "2", 5)
        .isFailure()).isTrue();
    assertThat(CreateOrderCommand.create(orderId, "Россия", value, "Тверская", "1", "2", 5)
        .isFailure()).isTrue();
    assertThat(CreateOrderCommand.create(orderId, "Россия", "Москва", value, "1", "2", 5)
        .isFailure()).isTrue();
    assertThat(CreateOrderCommand.create(orderId, "Россия", "Москва", "Тверская", value, "2", 5)
        .isFailure()).isTrue();
    assertThat(CreateOrderCommand.create(orderId, "Россия", "Москва", "Тверская", "1", value, 5)
        .isFailure()).isTrue();
  }

  @ParameterizedTest
  @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
  void shouldRejectNonPositiveVolume(int volume) {
    var result = CreateOrderCommand.create(UUID.randomUUID(), "Россия", "Москва", "Тверская",
        "1", "2", volume);

    assertThat(result.isFailure()).isTrue();
    assertThat(result.getError().getCode()).isEqualTo("value.is.out.of.range");
  }

  @Test
  void shouldKeepAddressAndValidatedVolume() {
    var orderId = UUID.randomUUID();

    var command = CreateOrderCommand.create(orderId, "Россия", "Москва", "Тверская", "1", "2", 5)
        .getValue();

    assertThat(command.getOrderId()).isEqualTo(orderId);
    assertThat(command.getCountry()).isEqualTo("Россия");
    assertThat(command.getCity()).isEqualTo("Москва");
    assertThat(command.getStreet()).isEqualTo("Тверская");
    assertThat(command.getHouse()).isEqualTo("1");
    assertThat(command.getApartment()).isEqualTo("2");
    assertThat(command.getVolume().getValue()).isEqualTo(5);
  }

  @Test
  void shouldRejectMissingAndEmptyIdentifiers() {
    var location = Location.create(1, 1).getValue();
    var validId = UUID.randomUUID();
    var emptyId = new UUID(0, 0);

    assertThat(CreateOrderCommand.create(null, "Россия", "Москва", "Тверская", "1", "2", 5)
        .isFailure()).isTrue();
    assertThat(CreateOrderCommand.create(emptyId, "Россия", "Москва", "Тверская", "1", "2", 5)
        .isFailure()).isTrue();
    assertThat(MoveCourierCommand.create(null, location).isFailure()).isTrue();
    assertThat(MoveCourierCommand.create(emptyId, location).isFailure()).isTrue();
    assertThat(MoveCourierCommand.create(validId, null).isFailure()).isTrue();
    assertThat(CompleteOrderCommand.create(null, validId).isFailure()).isTrue();
    assertThat(CompleteOrderCommand.create(emptyId, validId).isFailure()).isTrue();
    assertThat(CompleteOrderCommand.create(validId, null).isFailure()).isTrue();
    assertThat(CompleteOrderCommand.create(validId, emptyId).isFailure()).isTrue();
  }
}
