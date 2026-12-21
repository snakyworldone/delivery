package microarch.delivery.adapters.out.postgres.outbox;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OutboxJpaRepository extends JpaRepository<OutboxMessage, UUID> {
  @Query(value = """
      SELECT message.*
      FROM outbox message
      WHERE message.processed_on_utc IS NULL
        AND NOT EXISTS (
          SELECT 1 FROM outbox earlier
          WHERE earlier.aggregate_type = message.aggregate_type
            AND earlier.aggregate_id = message.aggregate_id
            AND earlier.processed_on_utc IS NULL
            AND (earlier.occurred_on_utc, earlier.id) < (message.occurred_on_utc, message.id)
        )
      ORDER BY message.occurred_on_utc, message.id
      LIMIT 20
      FOR UPDATE OF message SKIP LOCKED
      """, nativeQuery = true)
  List<OutboxMessage> lockPendingBatch();
}
