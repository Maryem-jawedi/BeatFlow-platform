package tn.ensi.psm.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.ensi.psm.entity.Commentaire;

import java.util.Optional;

public interface CommentaireRepository extends JpaRepository<Commentaire, Long> {
    Optional<Commentaire> findByIdAndVersionId(Long id, Long versionId);
    long countByResoluFalseAndAuteurType(Commentaire.Auteur auteurType);
}
