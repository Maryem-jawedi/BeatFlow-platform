package tn.ensi.psm.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.ensi.psm.dto.StudioDtos.*;
import tn.ensi.psm.service.StudioService;

/**
 * Portail de l'artiste : accessible SANS compte, uniquement avec la clé secrète du lien de partage.
 * L'artiste ne voit que son projet (sans le budget) et ne peut que commenter et donner sa décision.
 */
@RestController
@RequestMapping("/api/portail/{token}")
@RequiredArgsConstructor
public class PortailController {

    private final StudioService studio;

    @GetMapping
    public PortailDto portail(@PathVariable String token) {
        return studio.portail(token);
    }

    @GetMapping("/versions/{versionId}/audio")
    public ResponseEntity<Resource> audio(@PathVariable String token, @PathVariable Long versionId) {
        return StudioController.reponseAudio(studio.portailAudio(token, versionId));
    }

    @PostMapping("/versions/{versionId}/commentaires")
    public ResponseEntity<CommentaireDto> commenter(@PathVariable String token, @PathVariable Long versionId,
                                                    @Valid @RequestBody NouveauCommentaire dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(studio.commenterClient(token, versionId, dto));
    }

    @PostMapping("/versions/{versionId}/decision")
    public VersionDto decider(@PathVariable String token, @PathVariable Long versionId,
                              @Valid @RequestBody Decision decision) {
        return studio.decider(token, versionId, decision);
    }
}
