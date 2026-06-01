package ru.chitaygorod.chitaigorod.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.chitaygorod.chitaigorod.entity.Manufacturer;

import java.util.Optional;

public interface ManufacturerRepository extends JpaRepository<Manufacturer, Long> {

    Optional<Manufacturer> findByName(String name);
}
