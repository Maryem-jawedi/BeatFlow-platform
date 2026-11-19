package tn.ensi.psm.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.ensi.psm.entity.Client;

public interface ClientRepository extends JpaRepository<Client, Long> {
}