package tn.ensi.psm.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.ensi.psm.entity.Projet;
import java.util.List;

public interface ProjetRepository extends JpaRepository<Projet, Long> {
    List<Projet> findByClientId(Long clientId);
}