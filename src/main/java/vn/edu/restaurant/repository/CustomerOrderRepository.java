package vn.edu.restaurant.repository;

import vn.edu.restaurant.domain.CustomerOrder;
import vn.edu.restaurant.domain.OrderStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.time.Instant;

public interface CustomerOrderRepository extends JpaRepository<CustomerOrder, Long> {
    @EntityGraph(attributePaths = "items")
    Optional<CustomerOrder> findByTrackingCode(String trackingCode);

    @EntityGraph(attributePaths = "items")
    Optional<CustomerOrder> findDetailedById(Long id);

    @EntityGraph(attributePaths = "items")
    List<CustomerOrder> findAllByStatusInOrderByCreatedAtAsc(Collection<OrderStatus> statuses);

    @EntityGraph(attributePaths = "items")
    List<CustomerOrder> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = "items")
    List<CustomerOrder> findByPaidAtGreaterThanEqualAndPaidAtLessThanOrderByPaidAtDesc(Instant from, Instant to);
}
