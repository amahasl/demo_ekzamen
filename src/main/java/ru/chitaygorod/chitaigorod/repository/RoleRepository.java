package ru.chitaygorod.chitaigorod.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.chitaygorod.chitaigorod.entity.Role;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByRoleName(String roleName);
}
