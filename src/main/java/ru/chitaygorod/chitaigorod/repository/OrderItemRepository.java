package ru.chitaygorod.chitaigorod.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.chitaygorod.chitaigorod.entity.OrderItem;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    boolean existsByProduct_Id(Long productId);
}
