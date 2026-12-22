package microarch.delivery.adapters.out.postgres;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import microarch.delivery.adapters.out.postgres.outbox.OutboxJob;
import microarch.delivery.adapters.out.postgres.outbox.OutboxJpaRepository;
import microarch.delivery.core.application.commands.AssignOrderCommand;
import microarch.delivery.core.application.commands.AssignOrderCommandHandler;
import microarch.delivery.core.application.commands.CompleteOrderCommand;
import microarch.delivery.core.application.commands.CompleteOrderCommandHandler;
import microarch.delivery.core.application.commands.CreateCourierCommand;
import microarch.delivery.core.application.commands.CreateCourierCommandHandler;
import microarch.delivery.core.application.commands.CreateOrderCommand;
import microarch.delivery.core.application.commands.CreateOrderCommandHandler;
import microarch.delivery.core.application.commands.MoveCourierCommand;
import microarch.delivery.core.application.commands.MoveCourierCommandHandler;
import microarch.delivery.core.application.queries.GetAllCouriersQuery;
import microarch.delivery.core.application.queries.GetAllCouriersQueryHandler;
import microarch.delivery.core.application.queries.GetNotCompletedOrdersQuery;
import microarch.delivery.core.application.queries.GetNotCompletedOrdersQueryHandler;
import microarch.delivery.core.application.queries.dto.LocationDto;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.kernel.Volume;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.domain.model.order.OrderStatus;
import microarch.delivery.core.domain.model.order.events.OrderAssignedDomainEvent;
import microarch.delivery.core.domain.model.order.events.OrderCompletedDomainEvent;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import queues.order.events.OrderEventsProto.OrderAssignedIntegrationEvent;
import queues.order.events.OrderEventsProto.OrderCompletedIntegrationEvent;

@SpringBootTest(properties = {"spring.jpa.hibernate.ddl-auto=create-drop",
    "app.kafka.order-events-topic=test.order.events"})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class OrderUseCasesIntegrationTest extends PostgresIntegrationTestBase {
  @Autowired
  private MockMvc mockMvc;
  @Autowired
  private CreateOrderCommandHandler createOrderHandler;
  @Autowired
  private CreateCourierCommandHandler createCourierHandler;
  @Autowired
  private MoveCourierCommandHandler moveCourierHandler;
  @Autowired
  private AssignOrderCommandHandler assignOrderHandler;
  @Autowired
  private CompleteOrderCommandHandler completeOrderHandler;
  @Autowired
  private GetAllCouriersQueryHandler getAllCouriersHandler;
  @Autowired
  private GetNotCompletedOrdersQueryHandler getNotCompletedOrdersHandler;
  @Autowired
  private CourierRepository courierRepository;
  @Autowired
  private TransactionTemplate transactionTemplate;
  @Autowired
  private OutboxJpaRepository outboxRepository;
  @Autowired
  private OutboxJob outboxJob;
  @MockitoBean
  private KafkaTemplate<String, byte[]> kafkaTemplate;
  @MockitoSpyBean
  private OrderRepository orderRepository;

  @Test
  void shouldPersistCreatedOrderAndCourierAndReturnDtos() {
    var orderId = UUID.randomUUID();
    var createOrder = CreateOrderCommand.create(orderId, "Россия", "Москва", "Тверская", "1", "2", 5)
        .getValue();

    var orderResult = createOrderHandler.handle(createOrder);
    var courierResult = createCourierHandler.handle(CreateCourierCommand.create("Иван").getValue());

    assertThat(orderResult.isSuccess()).isTrue();
    assertThat(orderResult.getValue()).isEqualTo(orderId);
    assertThat(courierResult.isSuccess()).isTrue();
    var savedOrder = orderRepository.findById(orderId).orElseThrow();
    assertThat(savedOrder.getStatus()).isEqualTo(OrderStatus.CREATED);
    assertThat(savedOrder.getVolume().getValue()).isEqualTo(5);
    assertThat(savedOrder.getLocation().getX()).isBetween(1, 10);
    assertThat(savedOrder.getLocation().getY()).isBetween(1, 10);
    var couriers = getAllCouriersHandler.handle(GetAllCouriersQuery.create().getValue()).getValue();
    assertThat(couriers).hasSize(1);
    assertThat(couriers.getFirst().id()).isEqualTo(courierResult.getValue());
    assertThat(couriers.getFirst().name()).isEqualTo("Иван");
    assertThat(couriers.getFirst().location()).isEqualTo(new LocationDto(1, 1));
    var orders = getNotCompletedOrdersHandler.handle(GetNotCompletedOrdersQuery.create().getValue())
        .getValue();
    assertThat(orders).hasSize(1);
    assertThat(orders.getFirst().id()).isEqualTo(orderId);
    assertThat(orders.getFirst().location()).isEqualTo(
        new LocationDto(savedOrder.getLocation().getX(), savedOrder.getLocation().getY()));
  }

  @Test
  void shouldReturnExistingOrderIdWhenPostIsRepeatedAfterDelivery() throws Exception {
    var order = createOrder(2, 2);
    order.changeStatus(OrderStatus.ASSIGNED).getOrElseThrow();
    order.changeStatus(OrderStatus.COMPLETED).getOrElseThrow();
    orderRepository.save(order);

    mockMvc.perform(post("/api/v1/orders")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "id": "%s",
                  "address": {"country": "Россия", "city": "Москва", "street": "Тверская",
                              "house": "1", "apartment": "2"},
                  "volume": 5
                }
                """.formatted(order.getId())))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.orderId").value(order.getId().toString()));

    verify(orderRepository, never()).insertIfAbsent(any(Order.class));
    var persisted = orderRepository.findById(order.getId()).orElseThrow();
    assertThat(persisted.getStatus()).isEqualTo(OrderStatus.COMPLETED);
    assertThat(persisted.getLocation()).isEqualTo(order.getLocation());
    assertThat(persisted.getVolume()).isEqualTo(order.getVolume());
  }

  @Test
  void shouldAssignMoveAndCompletePersistedOrder() {
    var order = createOrder(2, 2);
    orderRepository.save(order);
    var courierId = createCourierHandler.handle(CreateCourierCommand.create("Иван").getValue())
        .getValue();

    var assignResult = assignOrderHandler.handle(AssignOrderCommand.create().getValue());

    assertThat(assignResult.isSuccess()).isTrue();
    assertThat(orderRepository.findById(order.getId()).orElseThrow().getStatus())
        .isEqualTo(OrderStatus.ASSIGNED);
    assertThat(getNotCompletedOrdersHandler.handle(GetNotCompletedOrdersQuery.create().getValue())
        .getValue()).hasSize(1);
    assertThat(courierRepository.findById(courierId).orElseThrow().canTakeOrder(createOrder(2, 2)))
        .isFalse();

    var moveResult = moveCourierHandler.handle(
        MoveCourierCommand.create(courierId, Location.create(1, 2).getValue()).getValue());
    var completeResult = completeOrderHandler.handle(
        CompleteOrderCommand.create(courierId, order.getId()).getValue());

    assertThat(moveResult.isSuccess()).isTrue();
    assertThat(completeResult.isSuccess()).isTrue();
    assertThat(orderRepository.findById(order.getId()).orElseThrow().getStatus())
        .isEqualTo(OrderStatus.COMPLETED);
    var courier = courierRepository.findById(courierId).orElseThrow();
    assertThat(courier.getLocation()).isEqualTo(Location.create(1, 2).getValue());
    assertThat(courier.canTakeOrder(createOrder(2, 2))).isTrue();
    assertThat(courier.completeOrder(order.getId()).getError().getCode())
        .isEqualTo("assignment.completed");
    assertThat(getNotCompletedOrdersHandler.handle(GetNotCompletedOrdersQuery.create().getValue())
        .getValue()).isEmpty();
  }

  @Test
  void shouldRetryOutboxDeliveryInOrderAfterKafkaFailure() throws Exception {
    var order = createOrder(1, 1);
    orderRepository.save(order);
    var courier = createCourier();
    courierRepository.save(courier);
    assignOrderHandler.handle(AssignOrderCommand.create().getValue()).getOrElseThrow();
    completeOrderHandler.handle(CompleteOrderCommand.create(courier.getId(), order.getId()).getValue())
        .getOrElseThrow();

    verify(kafkaTemplate, never()).send(ArgumentMatchers.<ProducerRecord<String, byte[]>>any());
    var pending = outboxRepository.findAll();
    assertThat(pending).extracting(message -> message.getEventType()).containsExactlyInAnyOrder(
        OrderAssignedDomainEvent.class.getName(), OrderCompletedDomainEvent.class.getName());
    assertThat(pending).allSatisfy(message -> {
      assertThat(message.getAggregateId()).isEqualTo(order.getId().toString());
      assertThat(message.getProcessedOnUtc()).isNull();
    });
    when(kafkaTemplate.send(ArgumentMatchers.<ProducerRecord<String, byte[]>>any()))
        .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("Kafka unavailable")))
        .thenReturn(CompletableFuture.completedFuture(null));

    outboxJob.run();

    assertThat(outboxRepository.findAll()).allSatisfy(message ->
        assertThat(message.getProcessedOnUtc()).isNull());

    outboxJob.run();

    assertThat(outboxRepository.findAll()).filteredOn(message -> message.getProcessedOnUtc() != null)
        .extracting(message -> message.getEventType()).containsExactly(OrderAssignedDomainEvent.class.getName());

    outboxJob.run();
    outboxJob.run();

    assertThat(outboxRepository.findAll()).allSatisfy(message ->
        assertThat(message.getProcessedOnUtc()).isNotNull());
    ArgumentCaptor<ProducerRecord<String, byte[]>> records = ArgumentCaptor.captor();
    verify(kafkaTemplate, times(3)).send(records.capture());
    var failedAttempt = records.getAllValues().getFirst();
    var assigned = records.getAllValues().get(1);
    var completed = records.getAllValues().getLast();
    assertThat(failedAttempt.value()).isEqualTo(assigned.value());
    assertOrderEvent(assigned, order.getId(), "order.events.OrderAssignedIntegrationEvent");
    assertOrderEvent(completed, order.getId(), "order.events.OrderCompletedIntegrationEvent");
    assertThat(OrderAssignedIntegrationEvent.parseFrom(assigned.value()).getOrderId())
        .isEqualTo(order.getId().toString());
    assertThat(OrderCompletedIntegrationEvent.parseFrom(completed.value()).getOrderId())
        .isEqualTo(order.getId().toString());
  }

  @Test
  void shouldRollBackOutboxMessageWithOrderAssignment() {
    var order = createOrder(1, 1);
    orderRepository.save(order);
    courierRepository.save(createCourier());

    transactionTemplate.executeWithoutResult(status -> {
      var result = assignOrderHandler.handle(AssignOrderCommand.create().getValue());
      assertThat(result.isSuccess()).isTrue();
      assertThat(outboxRepository.findAll()).singleElement().satisfies(message ->
          assertThat(message.getEventType()).isEqualTo(OrderAssignedDomainEvent.class.getName()));
      status.setRollbackOnly();
    });

    assertThat(outboxRepository.findAll()).isEmpty();
    assertThat(orderRepository.findById(order.getId()).orElseThrow().getStatus())
        .isEqualTo(OrderStatus.CREATED);
  }

  @Test
  void shouldSkipOutboxMessageLockedByAnotherWorker() {
    orderRepository.save(createOrder(1, 1));
    courierRepository.save(createCourier());
    assignOrderHandler.handle(AssignOrderCommand.create().getValue()).getOrElseThrow();
    var competingTransaction = new TransactionTemplate(transactionTemplate.getTransactionManager());
    competingTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

    transactionTemplate.executeWithoutResult(status -> {
      assertThat(outboxRepository.lockPendingBatch()).hasSize(1);
      competingTransaction.executeWithoutResult(competingStatus -> outboxJob.run());
    });

    verify(kafkaTemplate, never()).send(ArgumentMatchers.<ProducerRecord<String, byte[]>>any());
    assertThat(outboxRepository.findAll()).singleElement().satisfies(message ->
        assertThat(message.getProcessedOnUtc()).isNull());
  }

  @Test
  void shouldNotPersistAnyChangesWhenCourierCannotCompleteOrder() {
    var order = createOrder(5, 5);
    var courier = createCourier();
    courier.takeOrder(order).getOrElseThrow();
    order.changeStatus(OrderStatus.ASSIGNED).getOrElseThrow();
    courierRepository.save(courier);
    orderRepository.save(order);

    var result = completeOrderHandler.handle(
        CompleteOrderCommand.create(courier.getId(), order.getId()).getValue());

    assertThat(result.isFailure()).isTrue();
    assertThat(result.getError().getCode()).isEqualTo("assignment.courier.faraway");
    assertThat(orderRepository.findById(order.getId()).orElseThrow().getStatus())
        .isEqualTo(OrderStatus.ASSIGNED);
    assertThat(courierRepository.findById(courier.getId()).orElseThrow()
        .canTakeOrder(createOrder(5, 5))).isFalse();
  }

  @Test
  void shouldRollBackAssignmentWhenSavingOrderFails() {
    var order = createOrder(1, 1);
    var courier = createCourier();
    courierRepository.save(courier);
    orderRepository.save(order);
    doThrow(new IllegalStateException("Cannot save order")).when(orderRepository).save(any(Order.class));

    assertThatThrownBy(() -> assignOrderHandler.handle(AssignOrderCommand.create().getValue()))
        .isInstanceOf(InvalidDataAccessApiUsageException.class)
        .hasRootCauseInstanceOf(IllegalStateException.class).hasMessage("Cannot save order");

    assertThat(orderRepository.findById(order.getId()).orElseThrow().getStatus())
        .isEqualTo(OrderStatus.CREATED);
    assertThat(courierRepository.findById(courier.getId()).orElseThrow()
        .canTakeOrder(createOrder(1, 1))).isTrue();
  }

  @Test
  void shouldRollBackCompletionWhenSavingOrderFails() {
    var order = createOrder(1, 1);
    var courier = createCourier();
    courier.takeOrder(order).getOrElseThrow();
    order.changeStatus(OrderStatus.ASSIGNED).getOrElseThrow();
    courierRepository.save(courier);
    orderRepository.save(order);
    doThrow(new IllegalStateException("Cannot save order")).when(orderRepository).save(any(Order.class));

    assertThatThrownBy(() -> completeOrderHandler.handle(
        CompleteOrderCommand.create(courier.getId(), order.getId()).getValue()))
        .isInstanceOf(InvalidDataAccessApiUsageException.class)
        .hasRootCauseInstanceOf(IllegalStateException.class).hasMessage("Cannot save order");

    assertThat(orderRepository.findById(order.getId()).orElseThrow().getStatus())
        .isEqualTo(OrderStatus.ASSIGNED);
    assertThat(courierRepository.findById(courier.getId()).orElseThrow()
        .canTakeOrder(createOrder(1, 1))).isFalse();
  }

  private static void assertOrderEvent(ProducerRecord<String, byte[]> record, UUID orderId,
      String eventType) {
    assertThat(record.topic()).isEqualTo("test.order.events");
    assertThat(record.key()).isEqualTo(orderId.toString());
    assertThat(record.headers().lastHeader("eventType").value())
        .isEqualTo(eventType.getBytes(StandardCharsets.UTF_8));
  }

  private static Courier createCourier() {
    return Courier.create("Иван", Location.create(1, 1).getValue()).getValue();
  }

  private static Order createOrder(int coordinateX, int coordinateY) {
    return Order.create(UUID.randomUUID(), Location.create(coordinateX, coordinateY).getValue(),
        Volume.create(20).getValue()).getValue();
  }
}
