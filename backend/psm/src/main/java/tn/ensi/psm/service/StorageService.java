package tn.ensi.psm.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Stocke les fichiers audio dans un dossier du serveur (app.uploads.dir).
 * Les fichiers sont renommés avec un UUID : le nom choisi par l'utilisateur ne sert jamais de chemin.
 */
@Slf4j
@Service
public class StorageService {

    private static final Set<String> EXTENSIONS = Set.of("mp3", "wav", "m4a", "aac", "flac", "ogg", "oga", "opus", "aif", "aiff");

    private final Path racine;

    public StorageService(@Value("${app.uploads.dir}") String dossier) throws IOException {
        this.racine = Path.of(dossier).toAbsolutePath().normalize();
        Files.createDirectories(racine);
        log.info("Fichiers audio stockés dans {}", racine);
    }

    /** Enregistre le fichier et renvoie son nom sur le disque */
    public String enregistrer(MultipartFile fichier) throws IOException {
        if (fichier == null || fichier.isEmpty()) {
            throw new IllegalArgumentException("Aucun fichier audio reçu");
        }
        String extension = extension(fichier.getOriginalFilename());
        boolean typeAudio = fichier.getContentType() != null && fichier.getContentType().startsWith("audio/");
        if (!EXTENSIONS.contains(extension) && !typeAudio) {
            throw new IllegalArgumentException("Format non supporté : envoyez un fichier audio (mp3, wav, m4a, flac, ogg...)");
        }
        String nom = UUID.randomUUID() + (extension.isEmpty() ? "" : "." + extension);
        try (InputStream in = fichier.getInputStream()) {
            Files.copy(in, chemin(nom), StandardCopyOption.REPLACE_EXISTING);
        }
        return nom;
    }

    public Resource lire(String nom) {
        Resource resource = new PathResource(chemin(nom));
        if (!resource.exists()) {
            throw new tn.ensi.psm.exception.ResourceNotFoundException("Fichier audio introuvable sur le serveur");
        }
        return resource;
    }

    public void supprimer(String nom) {
        try {
            Files.deleteIfExists(chemin(nom));
        } catch (IOException e) {
            log.warn("Impossible de supprimer {} : {}", nom, e.getMessage());
        }
    }

    private Path chemin(String nom) {
        Path p = racine.resolve(nom).normalize();
        if (!p.startsWith(racine)) {                      // protection contre "../../"
            throw new IllegalArgumentException("Nom de fichier invalide");
        }
        return p;
    }

    private static String extension(String nomOriginal) {
        if (nomOriginal == null || !nomOriginal.contains(".")) return "";
        return nomOriginal.substring(nomOriginal.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }
}
