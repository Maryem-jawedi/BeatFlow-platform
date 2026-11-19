package tn.ensi.psm.dto;

import jakarta.validation.constraints.NotBlank;
import tn.ensi.psm.entity.Role;
import tn.ensi.psm.entity.User;

import java.util.Comparator;
import java.util.List;

/** Utilisateur tel qu'affiché dans la page d'administration (jamais le mot de passe) */
public record UtilisateurDto(Long id, String email, String tel, String nom, String prenom, List<RoleDto> roles) {

    public record RoleDto(Long id, String libelle) { }

    public record ChangementRole(@NotBlank(message = "Le rôle est obligatoire") String role) { }

    public static UtilisateurDto of(User u) {
        List<RoleDto> roles = u.getRoles().stream()
                .sorted(Comparator.comparing(Role::getLibelle))
                .map(r -> new RoleDto(r.getId(), r.getLibelle()))
                .toList();
        return new UtilisateurDto(u.getId(), u.getEmail(), u.getTel(), u.getNom(), u.getPrenom(), roles);
    }
}
