package tn.ensi.psm.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import tn.ensi.psm.dto.UtilisateurDto;
import tn.ensi.psm.service.UtilisateurService;

import java.util.List;

/** Administration des comptes : réservée au rôle ADMIN (voir SecurityConfig, /api/users/**) */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UtilisateurController {

    private final UtilisateurService utilisateurService;

    @GetMapping
    public List<UtilisateurDto> getAll() {
        return utilisateurService.findAll();
    }

    @PutMapping("/{id}/role")
    public UtilisateurDto changerRole(@PathVariable Long id, @Valid @RequestBody UtilisateurDto.ChangementRole body,
                                      Authentication auth) {
        return utilisateurService.changerRole(id, body.role(), auth.getName());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Long id, Authentication auth) {
        utilisateurService.supprimer(id, auth.getName());
        return ResponseEntity.noContent().build();
    }
}
