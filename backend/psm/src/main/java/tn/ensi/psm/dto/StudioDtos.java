package tn.ensi.psm.dto;

import jakarta.validation.constraints.*;
import tn.ensi.psm.entity.Commentaire;
import tn.ensi.psm.entity.StatutProjet;
import tn.ensi.psm.entity.StatutVersion;
import tn.ensi.psm.entity.VersionAudio;

import java.time.LocalDateTime;
import java.util.List;

/** Objets échangés par le studio (équipe) et le portail (artiste). */
public final class StudioDtos {

    private StudioDtos() { }

    public record CommentaireDto(Long id, double positionSecondes, String texte, String auteur,
                                 Commentaire.Auteur auteurType, LocalDateTime dateCreation, boolean resolu) {
        public static CommentaireDto of(Commentaire c) {
            return new CommentaireDto(c.getId(), c.getPositionSecondes(), c.getTexte(), c.getAuteur(),
                    c.getAuteurType(), c.getDateCreation(), c.isResolu());
        }
    }

    public record VersionDto(Long id, String titre, String nomOriginal, long taille, LocalDateTime dateAjout,
                             StatutVersion statut, LocalDateTime dateDecision, String messageDecision,
                             List<CommentaireDto> commentaires) {
        public static VersionDto of(VersionAudio v) {
            return new VersionDto(v.getId(), v.getTitre(), v.getNomOriginal(), v.getTaille(), v.getDateAjout(),
                    v.getStatut(), v.getDateDecision(), v.getMessageDecision(),
                    v.getCommentaires().stream().map(CommentaireDto::of).toList());
        }
    }

    /** Ce que voit l'artiste : pas de budget ni d'informations internes */
    public record PortailDto(String projet, String description, String client, Integer duree,
                             StatutProjet statut, List<VersionDto> versions) { }

    public record NouveauCommentaire(
            @PositiveOrZero(message = "Position invalide") double positionSecondes,
            @NotBlank(message = "Le commentaire est vide") @Size(max = 1000) String texte,
            @Size(max = 100) String auteur) { }

    public record Decision(
            @NotNull(message = "Choisissez Approuver ou Demander des modifications") StatutVersion decision,
            @Size(max = 1000) String message) { }

    public record ChangementStatut(@NotNull StatutProjet statut) { }

    public record LienPortail(String token) { }
}
