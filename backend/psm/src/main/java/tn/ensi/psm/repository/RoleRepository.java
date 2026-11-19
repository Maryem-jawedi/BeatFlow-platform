package tn.ensi.psm.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.ensi.psm.entity.Role;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByLibelle(String libelle);
}