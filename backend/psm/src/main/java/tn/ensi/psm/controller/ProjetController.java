package tn.ensi.psm.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.ensi.psm.entity.Projet;
import tn.ensi.psm.service.ProjetService;

import java.util.List;

@RestController
@RequestMapping("/api/projets")
@RequiredArgsConstructor
public class ProjetController {

    private final ProjetService projetService;

    @GetMapping
    public List<Projet> getAll() {
        return projetService.findAll();
    }

    @GetMapping("/{id}")
    public Projet getById(@PathVariable Long id) {
        return projetService.findById(id);
    }

    @PostMapping
    public ResponseEntity<Projet> create(@Valid @RequestBody Projet projet) {
        return ResponseEntity.status(HttpStatus.CREATED).body(projetService.create(projet));
    }

    @PutMapping("/{id}")
    public Projet update(@PathVariable Long id, @Valid @RequestBody Projet projet) {
        return projetService.update(id, projet);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        projetService.delete(id);
        return ResponseEntity.noContent().build();
    }
}