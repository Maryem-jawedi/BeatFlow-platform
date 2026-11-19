package tn.ensi.psm.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import tn.ensi.psm.entity.User;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.admin.email}")
    private String adminEmail;

    @Value("${app.mail.from}")
    private String from;

    public void notifyAdminNewUser(User user) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(adminEmail);
            message.setSubject("BeatFlow - Nouvelle inscription");
            message.setText("""
                    Bonjour,

                    Un nouvel utilisateur vient de s'inscrire sur BeatFlow :

                    Nom : %s %s
                    Email : %s
                    Téléphone : %s

                    Il a été créé avec le rôle COLLABORATEUR.
                    """.formatted(user.getPrenom(), user.getNom(), user.getEmail(),
                                  user.getTel() == null ? "-" : user.getTel()));
            mailSender.send(message);
        } catch (Exception e) {
            // Un problème d'envoi ne doit jamais empêcher l'inscription
            log.error("Échec de l'envoi de l'email à l'admin : {}", e.getMessage());
        }
    }
}