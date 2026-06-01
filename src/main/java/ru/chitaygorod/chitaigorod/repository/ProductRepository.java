package ru.chitaygorod.chitaigorod.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.chitaygorod.chitaigorod.entity.Product;

public interface ProductRepository extends JpaRepository<Product, Long> {
}
