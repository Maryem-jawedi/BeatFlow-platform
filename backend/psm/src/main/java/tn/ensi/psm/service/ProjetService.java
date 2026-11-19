package tn.ensi.psm.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.ensi.psm.entity.Client;
import tn.ensi.psm.entity.Projet;
import tn.ensi.psm.exception.ResourceNotFoundException;
import tn.ensi.psm.repository.ProjetRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProjetService {

    private final ProjetRepository projetRepository;
    private final ClientService clientService;
    private final StudioService studioService;

    public List<Projet> findAll() {
        return projetRepository.findAll();
    }

    public Projet findById(Long id) {
        return projetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Projet introuvable avec l'id " + id));
    }

    public List<Projet> findByClient(Long clientId) {
        clientService.findById(clientId);               // 404 si le client n'existe pas
        return projetRepository.findByClientId(clientId);
    }

    public Projet create(Projet projet) {
        projet.setId(null);
        projet.setStatut(tn.ensi.psm.entity.StatutProjet.PREPARATION);
        projet.setPortailToken(null);          // le lien de partage se crée uniquement via /portail
        projet.setClient(resolveClient(projet));
        return projetRepository.save(projet);
    }

    public Projet update(Long id, Projet data) {
        Projet existing = findById(id);
        existing.setLibelle(data.getLibelle());
        existing.setBudget(data.getBudget());
        existing.setDuree(data.getDuree());
        existing.setDescription(data.getDescription());
        if (data.getClient() != null && data.getClient().getId() != null) {
            existing.setClient(resolveClient(data));
        }
        return projetRepository.save(existing);
    }

    public void delete(Long id) {
        Projet projet = findById(id);
        studioService.supprimerFichiers(projet);   // les fichiers audio sont sur le disque, pas en base
        projetRepository.delete(projet);
    }

    // Vérifie que le client référencé existe réellement
    private Client resolveClient(Projet projet) {
        if (projet.getClient() == null || projet.getClient().getId() == null) {
            throw new IllegalArgumentException("Le client du projet est obligatoire (client.id)");
        }
        return clientService.findById(projet.getClient().getId());
    }
}