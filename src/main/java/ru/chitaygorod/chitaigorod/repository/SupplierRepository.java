package ru.chitaygorod.chitaigorod.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.chitaygorod.chitaigorod.entity.Supplier;

import java.util.Optional;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    Optional<Supplier> findByName(String name);
}
