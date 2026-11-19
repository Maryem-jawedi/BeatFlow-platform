package tn.ensi.psm.service;

import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import tn.ensi.psm.dto.StudioDtos.*;
import tn.ensi.psm.entity.*;
import tn.ensi.psm.exception.ResourceNotFoundException;
import tn.ensi.psm.repository.CommentaireRepository;
import tn.ensi.psm.repository.ProjetRepository;
import tn.ensi.psm.repository.VersionAudioRepository;

import java.io.IOException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;

/**
 * Versions audio, commentaires horodatés, validation des livrables et portail client.
 * Côté équipe on travaille par identifiant de projet ; côté artiste par la clé secrète du lien.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class StudioService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final ProjetRepository projetRepository;
    private final VersionAudioRepository versionRepository;
    private final CommentaireRepository commentaireRepository;
    private final StorageService storage;

    // ------------------------------------------------------------------ équipe

    @Transactional(readOnly = true)
    public List<VersionDto> versions(Long projetId) {
        projet(projetId);
        return versionRepository.findByProjetIdOrderByDateAjoutDesc(projetId).stream().map(VersionDto::of).toList();
    }

    public VersionDto ajouterVersion(Long projetId, String titre, MultipartFile fichier) throws IOException {
        Projet projet = projet(projetId);
        if (titre == null || titre.isBlank()) {
            throw new IllegalArgumentException("Donnez un titre à la version (ex. Mix V2)");
        }
        VersionAudio v = new VersionAudio();
        v.setProjet(projet);
        v.setTitre(titre.trim());
        v.setFichier(storage.enregistrer(fichier));
        v.setNomOriginal(fichier.getOriginalFilename());
        v.setContentType(fichier.getContentType());
        v.setTaille(fichier.getSize());
        v.setDateAjout(LocalDateTime.now());
        return VersionDto.of(versionRepository.save(v));
    }

    public void supprimerVersion(Long projetId, Long versionId) {
        VersionAudio v = version(projetId, versionId);
        versionRepository.delete(v);
        storage.supprimer(v.getFichier());
    }

    @Transactional(readOnly = true)
    public Fichier audio(Long projetId, Long versionId) {
        VersionAudio v = version(projetId, versionId);
        return new Fichier(storage.lire(v.getFichier()), v.getContentType());
    }

    public CommentaireDto commenterEquipe(Long projetId, Long versionId, NouveauCommentaire dto, String auteur) {
        return CommentaireDto.of(commenter(version(projetId, versionId), dto, auteur, Commentaire.Auteur.EQUIPE));
    }

    public CommentaireDto basculerResolu(Long projetId, Long versionId, Long commentaireId) {
        version(projetId, versionId);
        Commentaire c = commentaireRepository.findByIdAndVersionId(commentaireId, versionId)
                .orElseThrow(() -> new ResourceNotFoundException("Commentaire introuvable"));
        c.setResolu(!c.isResolu());
        return CommentaireDto.of(c);
    }

    public Projet changerStatut(Long projetId, StatutProjet statut) {
        Projet p = projet(projetId);
        p.setStatut(statut);
        return p;
    }

    /** Crée (ou remplace) le lien secret : l'ancien lien cesse immédiatement de fonctionner */
    public String creerLien(Long projetId) {
        Projet p = projet(projetId);
        byte[] octets = new byte[24];
        RANDOM.nextBytes(octets);
        p.setPortailToken(Base64.getUrlEncoder().withoutPadding().encodeToString(octets));
        return p.getPortailToken();
    }

    public void supprimerLien(Long projetId) {
        projet(projetId).setPortailToken(null);
    }

    /** À appeler avant de supprimer un projet : efface ses fichiers audio du disque */
    public void supprimerFichiers(Projet projet) {
        projet.getVersions().forEach(v -> storage.supprimer(v.getFichier()));
    }

    /** Nombre de commentaires d'artistes pas encore traités (pour la page d'accueil) */
    @Transactional(readOnly = true)
    public long retoursNonTraites() {
        return commentaireRepository.countByResoluFalseAndAuteurType(Commentaire.Auteur.CLIENT);
    }

    // ------------------------------------------------------------------ artiste (portail)

    @Transactional(readOnly = true)
    public PortailDto portail(String token) {
        Projet p = parToken(token);
        List<VersionDto> versions = versionRepository.findByProjetIdOrderByDateAjoutDesc(p.getId())
                .stream().map(VersionDto::of).toList();
        return new PortailDto(p.getLibelle(), p.getDescription(), p.getClient().getNom(), p.getDuree(),
                p.getStatut(), versions);
    }

    @Transactional(readOnly = true)
    public Fichier portailAudio(String token, Long versionId) {
        return audio(parToken(token).getId(), versionId);
    }

    public CommentaireDto commenterClient(String token, Long versionId, NouveauCommentaire dto) {
        Projet p = parToken(token);
        String auteur = dto.auteur() == null || dto.auteur().isBlank() ? p.getClient().getNom() : dto.auteur().trim();
        return CommentaireDto.of(commenter(version(p.getId(), versionId), dto, auteur, Commentaire.Auteur.CLIENT));
    }

    public VersionDto decider(String token, Long versionId, Decision decision) {
        if (decision.decision() == StatutVersion.EN_ATTENTE) {
            throw new IllegalArgumentException("Choisissez Approuver ou Demander des modifications");
        }
        VersionAudio v = version(parToken(token).getId(), versionId);
        v.setStatut(decision.decision());
        v.setDateDecision(LocalDateTime.now());
        v.setMessageDecision(decision.message() == null || decision.message().isBlank() ? null : decision.message().trim());
        return VersionDto.of(v);
    }

    // ------------------------------------------------------------------ outils

    public record Fichier(Resource resource, String contentType) { }

    private Commentaire commenter(VersionAudio v, NouveauCommentaire dto, String auteur, Commentaire.Auteur type) {
        Commentaire c = new Commentaire();
        c.setVersion(v);
        c.setPositionSecondes(Math.round(dto.positionSecondes() * 10) / 10.0);   // au dixième de seconde
        c.setTexte(dto.texte().trim());
        c.setAuteur(auteur);
        c.setAuteurType(type);
        c.setDateCreation(LocalDateTime.now());
        return commentaireRepository.save(c);
    }

    private Projet projet(Long id) {
        return projetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Projet introuvable avec l'id " + id));
    }

    private VersionAudio version(Long projetId, Long versionId) {
        return versionRepository.findByIdAndProjetId(versionId, projetId)
                .orElseThrow(() -> new ResourceNotFoundException("Version introuvable pour ce projet"));
    }

    private Projet parToken(String token) {
        if (token == null || token.length() < 20) {
            throw new ResourceNotFoundException("Lien de partage invalide ou désactivé");
        }
        return projetRepository.findByPortailToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Lien de partage invalide ou désactivé"));
    }
}
