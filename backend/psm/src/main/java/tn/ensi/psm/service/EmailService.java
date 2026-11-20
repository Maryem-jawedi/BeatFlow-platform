package tn.ensi.psm.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import tn.ensi.psm.entity.User;

import java.util.concurrent.CompletableFuture;

/**
 * Notifications par e-mail, envoyées avec Gmail (mot de passe d'application).
 * Le compte d'envoi vient de MAIL_USERNAME / MAIL_PASSWORD (fichier secrets.properties en local,
 * variables d'environnement sur Railway). Sans compte configuré, rien n'est envoyé.
 */
@Service
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;
    private final String expediteur;
    private final String destinataire;

    public EmailService(JavaMailSender mailSender,
                        @Value("${spring.mail.username:}") String expediteur,
                        @Value("${app.mail.admin-to}") String destinataire) {
        this.mailSender = mailSender;
        this.expediteur = expediteur;
        this.destinataire = destinataire;
    }

    /** Prévient l'administrateur qu'un nouveau compte a été créé (en arrière-plan : l'inscription n'attend pas) */
    public CompletableFuture<Void> notifyAdminNewUser(User user) {
        if (expediteur == null || expediteur.isBlank()) {
            log.warn("E-mail non envoyé : aucun compte Gmail configuré (MAIL_USERNAME / MAIL_PASSWORD, voir README).");
            return CompletableFuture.completedFuture(null);
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("BeatFlow <" + expediteur + ">");      // Gmail impose son propre compte comme expéditeur
        message.setTo(destinataire);
        message.setSubject("BeatFlow - Nouvelle inscription : " + user.getPrenom() + " " + user.getNom());
        message.setText("""
                Bonjour,

                Un nouvel utilisateur vient de s'inscrire sur BeatFlow :

                Nom : %s %s
                Email : %s
                Téléphone : %s

                Il a été créé avec le rôle COLLABORATEUR.
                Vous pouvez changer son rôle depuis la page « Utilisateurs ».
                """.formatted(user.getPrenom(), user.getNom(), user.getEmail(),
                              user.getTel() == null || user.getTel().isBlank() ? "-" : user.getTel()));

        return CompletableFuture.runAsync(() -> {
            try {
                mailSender.send(message);
                log.info("E-mail de nouvelle inscription envoyé à {}", destinataire);
            } catch (Exception e) {
                // Un problème d'envoi ne doit jamais empêcher l'inscription
                log.error("Échec de l'envoi de l'email à {} : {}", destinataire, e.getMessage());
            }
        });
    }
}
