package tn.ensi.psm.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.ensi.psm.entity.VersionAudio;

import java.util.List;
import java.util.Optional;

public interface VersionAudioRepository extends JpaRepository<VersionAudio, Long> {
    List<VersionAudio> findByProjetIdOrderByDateAjoutDesc(Long projetId);
    Optional<VersionAudio> findByIdAndProjetId(Long id, Long projetId);
}
