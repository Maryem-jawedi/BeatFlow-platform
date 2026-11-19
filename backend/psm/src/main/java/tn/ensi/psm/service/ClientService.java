package tn.ensi.psm.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.ensi.psm.entity.Client;
import tn.ensi.psm.exception.ResourceNotFoundException;
import tn.ensi.psm.repository.ClientRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ClientService {

    private final ClientRepository clientRepository;
    private final StudioService studioService;

    public List<Client> findAll() {
        return clientRepository.findAll();
    }

    public Client findById(Long id) {
        return clientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Client introuvable avec l'id " + id));
    }

    public Client create(Client client) {
        client.setId(null);               // force la création d'un nouveau client
        return clientRepository.save(client);
    }

    public Client update(Long id, Client data) {
        Client existing = findById(id);
        existing.setNom(data.getNom());
        existing.setTel(data.getTel());
        existing.setEmail(data.getEmail());
        existing.setAdresse(data.getAdresse());
        return clientRepository.save(existing);
    }

    public void delete(Long id) {
        Client existing = findById(id);
        existing.getProjets().forEach(studioService::supprimerFichiers);
        clientRepository.delete(existing);
    }
}