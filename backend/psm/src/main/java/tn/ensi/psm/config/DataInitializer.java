package tn.ensi.psm.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import tn.ensi.psm.entity.Role;
import tn.ensi.psm.entity.User;
import tn.ensi.psm.repository.RoleRepository;
import tn.ensi.psm.repository.UserRepository;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner init(RoleRepository roleRepository,
                           UserRepository userRepository,
                           PasswordEncoder passwordEncoder,
                           @Value("${app.admin.email}") String adminEmail,
                           @Value("${app.admin.password}") String adminPassword) {
        return args -> {
            // 1) Les deux rôles
            for (String libelle : new String[]{"ADMIN", "COLLABORATEUR"}) {
                if (roleRepository.findByLibelle(libelle).isEmpty()) {
                    roleRepository.save(new Role(null, libelle));
                }
            }

            // 2) Le compte administrateur
            if (!userRepository.existsByEmail(adminEmail)) {
                Role adminRole = roleRepository.findByLibelle("ADMIN").orElseThrow();
                User admin = new User();
                admin.setNom("Admin");
                admin.setPrenom("BeatFlow");
                admin.setEmail(adminEmail);
                admin.setTel("00000000");
                admin.setPassword(passwordEncoder.encode(adminPassword));
                admin.getRoles().add(adminRole);
                userRepository.save(admin);
            }
        };
    }
}