package tn.ensi.psm.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Commentaire placé à un instant précis d'une version, ex. 01:24 — « Baisser un peu la voix ici ? » */
@Entity
@Getter @Setter
@NoArgsConstructor
public class Commentaire {

    public enum Auteur { CLIENT, EQUIPE }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "version_id")
    private VersionAudio version;

    /** Position dans le morceau, en secondes */
    private double positionSecondes;

    @Column(nullable = false, length = 1000)
    private String texte;

    @Column(nullable = false)
    private String auteur;

    @Enumerated(EnumType.STRING)
    private Auteur auteurType;

    private LocalDateTime dateCreation;

    private boolean resolu;
}
