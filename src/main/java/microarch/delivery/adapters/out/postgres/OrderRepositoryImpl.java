package microarch.delivery.adapters.out.postgres;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.domain.model.order.OrderStatus;
import microarch.delivery.core.ports.OrderRepository;
import org.springframework.stereotype.Repository;

@Repository
public class OrderRepositoryImpl implements OrderRepository {
  private final OrderJpaRepository jpa;

  public OrderRepositoryImpl(OrderJpaRepository jpa) {
    this.jpa = jpa;
  }

  @Override
  public void save(Order order) {
    jpa.save(order);
  }

  @Override
  public void insertIfAbsent(Order order) {
    var location = order.getLocation();
    jpa.insertIfAbsent(order.getId(), location.getX(), location.getY(),
        order.getVolume().getValue(), order.getStatus().name());
  }

  @Override
  public Optional<Order> findById(UUID orderId) {
    return jpa.findById(orderId);
  }

  @Override
  public Optional<Order> findAnyCreated() {
    return jpa.findFirstByStatus(OrderStatus.CREATED);
  }

  @Override
  public List<Order> findAllAssigned() {
    return jpa.findAllByStatus(OrderStatus.ASSIGNED);
  }

  @Override
  public List<Order> findAllNotCompleted() {
    return jpa.findAllByStatusIn(List.of(OrderStatus.CREATED, OrderStatus.ASSIGNED));
  }
}
