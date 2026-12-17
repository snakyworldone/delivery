package microarch.delivery.adapters.out.postgres;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.domain.model.order.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface OrderJpaRepository extends JpaRepository<Order, UUID> {
  @Transactional
  @Modifying
  @Query(value = """
      INSERT INTO orders (id, location_x, location_y, volume, status)
      VALUES (:id, :locationX, :locationY, :volume, :status)
      ON CONFLICT (id) DO NOTHING
      """, nativeQuery = true)
  void insertIfAbsent(UUID id, int locationX, int locationY, int volume, String status);

  Optional<Order> findFirstByStatus(OrderStatus status);

  List<Order> findAllByStatus(OrderStatus status);

  List<Order> findAllByStatusIn(List<OrderStatus> statuses);
}
