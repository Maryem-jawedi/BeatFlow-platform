package tn.ensi.psm.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tn.ensi.psm.dto.StudioDtos.*;
import tn.ensi.psm.entity.Projet;
import tn.ensi.psm.repository.UserRepository;
import tn.ensi.psm.service.StudioService;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Espace "studio" de l'équipe pour un projet : versions audio, commentaires, statut et lien de partage.
 * Droits (voir SecurityConfig) : GET/POST pour tous les membres, PUT/DELETE et création du lien pour l'ADMIN.
 */
@RestController
@RequiredArgsConstructor
public class StudioController {

    private final StudioService studio;
    private final UserRepository userRepository;

    @GetMapping("/api/projets/{projetId}/versions")
    public List<VersionDto> versions(@PathVariable Long projetId) {
        return studio.versions(projetId);
    }

    @PostMapping(value = "/api/projets/{projetId}/versions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<VersionDto> ajouterVersion(@PathVariable Long projetId,
                                                     @RequestParam String titre,
                                                     @RequestParam MultipartFile fichier) throws IOException {
        return ResponseEntity.status(HttpStatus.CREATED).body(studio.ajouterVersion(projetId, titre, fichier));
    }

    @DeleteMapping("/api/projets/{projetId}/versions/{versionId}")
    public ResponseEntity<Void> supprimerVersion(@PathVariable Long projetId, @PathVariable Long versionId) {
        studio.supprimerVersion(projetId, versionId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/projets/{projetId}/versions/{versionId}/audio")
    public ResponseEntity<Resource> audio(@PathVariable Long projetId, @PathVariable Long versionId) {
        return reponseAudio(studio.audio(projetId, versionId));
    }

    @PostMapping("/api/projets/{projetId}/versions/{versionId}/commentaires")
    public ResponseEntity<CommentaireDto> commenter(@PathVariable Long projetId, @PathVariable Long versionId,
                                                    @Valid @RequestBody NouveauCommentaire dto, Authentication auth) {
        String auteur = userRepository.findByEmail(auth.getName())
                .map(u -> u.getPrenom() + " " + u.getNom()).orElse(auth.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(studio.commenterEquipe(projetId, versionId, dto, auteur));
    }

    /** Marque un commentaire comme traité (ou le rouvre) */
    @PostMapping("/api/projets/{projetId}/versions/{versionId}/commentaires/{commentaireId}/resoudre")
    public CommentaireDto resoudre(@PathVariable Long projetId, @PathVariable Long versionId,
                                   @PathVariable Long commentaireId) {
        return studio.basculerResolu(projetId, versionId, commentaireId);
    }

    @PutMapping("/api/projets/{projetId}/statut")
    public Projet changerStatut(@PathVariable Long projetId, @Valid @RequestBody ChangementStatut dto) {
        return studio.changerStatut(projetId, dto.statut());
    }

    @PostMapping("/api/projets/{projetId}/portail")
    public LienPortail creerLien(@PathVariable Long projetId) {
        return new LienPortail(studio.creerLien(projetId));
    }

    @DeleteMapping("/api/projets/{projetId}/portail")
    public ResponseEntity<Void> supprimerLien(@PathVariable Long projetId) {
        studio.supprimerLien(projetId);
        return ResponseEntity.noContent().build();
    }

    /** Commentaires d'artistes pas encore traités, affichés sur la page d'accueil */
    @GetMapping("/api/studio/retours")
    public Map<String, Long> retours() {
        return Map.of("nonTraites", studio.retoursNonTraites());
    }

    static ResponseEntity<Resource> reponseAudio(StudioService.Fichier f) {
        MediaType type;
        try {
            type = f.contentType() != null ? MediaType.parseMediaType(f.contentType()) : MediaType.APPLICATION_OCTET_STREAM;
        } catch (Exception e) {
            type = MediaType.APPLICATION_OCTET_STREAM;
        }
        // Renvoyer une Resource permet à Spring de gérer les requêtes "Range" (avance rapide dans le lecteur)
        return ResponseEntity.ok().contentType(type).body(f.resource());
    }
}
