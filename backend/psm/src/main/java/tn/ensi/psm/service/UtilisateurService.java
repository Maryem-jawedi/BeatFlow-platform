package tn.ensi.psm.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.ensi.psm.dto.UtilisateurDto;
import tn.ensi.psm.entity.Role;
import tn.ensi.psm.entity.User;
import tn.ensi.psm.exception.ResourceNotFoundException;
import tn.ensi.psm.repository.RoleRepository;
import tn.ensi.psm.repository.UserRepository;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Gestion des comptes par l'administrateur.
 * Règles vérifiées côté serveur (l'interface les applique aussi, mais l'API peut être appelée directement) :
 *  - on ne peut ni modifier son propre rôle ni supprimer son propre compte ;
 *  - il reste toujours au moins un administrateur.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class UtilisateurService {

    private static final Set<String> ROLES = Set.of("ADMIN", "COLLABORATEUR");

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    @Transactional(readOnly = true)
    public List<UtilisateurDto> findAll() {
        return userRepository.findAll().stream()
                .sorted(Comparator.comparing(User::getId))
                .map(UtilisateurDto::of)
                .toList();
    }

    public UtilisateurDto changerRole(Long id, String role, String emailConnecte) {
        String libelle = role == null ? "" : role.trim().toUpperCase(Locale.ROOT);
        if (!ROLES.contains(libelle)) {
            throw new IllegalArgumentException("Rôle inconnu : " + role + " (ADMIN ou COLLABORATEUR)");
        }
        User user = trouver(id);
        if (user.getEmail().equalsIgnoreCase(emailConnecte)) {
            throw new IllegalArgumentException("Vous ne pouvez pas modifier votre propre rôle");
        }
        if (estAdmin(user) && !libelle.equals("ADMIN") && nombreAdmins() <= 1) {
            throw new IllegalArgumentException("Il doit rester au moins un administrateur");
        }
        Role nouveau = roleRepository.findByLibelle(libelle)
                .orElseThrow(() -> new IllegalStateException("Rôle " + libelle + " absent de la base"));
        user.getRoles().clear();          // un utilisateur a un seul rôle à la fois
        user.getRoles().add(nouveau);
        return UtilisateurDto.of(user);
    }

    public void supprimer(Long id, String emailConnecte) {
        User user = trouver(id);
        if (user.getEmail().equalsIgnoreCase(emailConnecte)) {
            throw new IllegalArgumentException("Vous ne pouvez pas supprimer votre propre compte");
        }
        if (estAdmin(user) && nombreAdmins() <= 1) {
            throw new IllegalArgumentException("Il doit rester au moins un administrateur");
        }
        userRepository.delete(user);
    }

    private User trouver(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable avec l'id " + id));
    }

    private static boolean estAdmin(User u) {
        return u.getRoles().stream().anyMatch(r -> "ADMIN".equals(r.getLibelle()));
    }

    private long nombreAdmins() {
        return userRepository.findAll().stream().filter(UtilisateurService::estAdmin).count();
    }
}
