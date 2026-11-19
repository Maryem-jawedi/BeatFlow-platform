package tn.ensi.psm.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
public class Projet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    private String libelle;

    @Positive
    private Double budget;        // en dinars

    @Positive
    private Integer duree;        // en jours

    @Column(length = 1000)
    private String description;

    @ManyToOne(optional = false)
    @JoinColumn(name = "client_id")   
    private Client client;

    /** Avancement du projet, visible par l'artiste sur son portail */
    @Enumerated(EnumType.STRING)
    private StatutProjet statut = StatutProjet.PREPARATION;

    /** Clé secrète du lien de partage avec l'artiste (null = portail désactivé) */
    @Column(unique = true, length = 64)
    private String portailToken;

    @JsonIgnore
    @OneToMany(mappedBy = "projet", cascade = CascadeType.REMOVE)
    private List<VersionAudio> versions = new ArrayList<>();

    /** Les projets créés avant l'ajout du statut n'en ont pas encore en base */
    @PostLoad
    void statutParDefaut() {
        if (statut == null) {
            statut = StatutProjet.PREPARATION;
        }
    }
}