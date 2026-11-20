package tn.ensi.psm.service;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import tn.ensi.psm.entity.User;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EmailServiceTest {

    private static User nouvelUtilisateur() {
        User u = new User();
        u.setPrenom("Sami");
        u.setNom("Ben Ali");
        u.setEmail("sami@beatflow.tn");
        u.setTel("22 333 444");
        return u;
    }

    @Test
    void envoieLaNotificationAMaryem_depuisLeCompteGmail() {
        JavaMailSender sender = mock(JavaMailSender.class);
        new EmailService(sender, "beatflow.envoi@gmail.com", "maryem.jawedi@ensi-uma.tn")
                .notifyAdminNewUser(nouvelUtilisateur()).join();

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(sender).send(captor.capture());
        SimpleMailMessage m = captor.getValue();
        assertThat(m.getTo()).containsExactly("maryem.jawedi@ensi-uma.tn");
        assertThat(m.getFrom()).isEqualTo("BeatFlow <beatflow.envoi@gmail.com>");
        assertThat(m.getSubject()).contains("Nouvelle inscription", "Sami Ben Ali");
        assertThat(m.getText()).contains("sami@beatflow.tn", "22 333 444", "COLLABORATEUR");
    }

    @Test
    void sansCompteGmail_rienNEstEnvoye() {
        JavaMailSender sender = mock(JavaMailSender.class);
        new EmailService(sender, "", "maryem.jawedi@ensi-uma.tn").notifyAdminNewUser(nouvelUtilisateur()).join();
        verifyNoInteractions(sender);
    }

    @Test
    void echecGmail_nEmpechePasLInscription() {
        JavaMailSender sender = mock(JavaMailSender.class);
        doThrow(new MailAuthenticationException("535 Username and Password not accepted"))
                .when(sender).send(any(SimpleMailMessage.class));
        assertThatCode(() -> new EmailService(sender, "x@gmail.com", "maryem.jawedi@ensi-uma.tn")
                .notifyAdminNewUser(nouvelUtilisateur()).join())
                .doesNotThrowAnyException();
    }
}
