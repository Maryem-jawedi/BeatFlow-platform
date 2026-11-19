package tn.ensi.psm.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Une version audio d'un projet (maquette, mix V1, mix V2, master...).
 * Le fichier est stocké sur le disque (voir StorageService) ; la base ne garde que son nom.
 */
@Entity
@Getter @Setter
@NoArgsConstructor
public class VersionAudio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "projet_id")
    private Projet projet;

    @Column(nullable = false)
    private String titre;

    /** Nom du fichier sur le disque (UUID + extension), jamais le nom envoyé par l'utilisateur. */
    @Column(nullable = false)
    private String fichier;

    private String nomOriginal;
    private String contentType;
    private long taille;

    private LocalDateTime dateAjout;

    @Enumerated(EnumType.STRING)
    private StatutVersion statut = StatutVersion.EN_ATTENTE;

    private LocalDateTime dateDecision;

    @Column(length = 1000)
    private String messageDecision;

    @OneToMany(mappedBy = "version", cascade = CascadeType.REMOVE)
    @OrderBy("positionSecondes ASC")
    private List<Commentaire> commentaires = new ArrayList<>();
}
