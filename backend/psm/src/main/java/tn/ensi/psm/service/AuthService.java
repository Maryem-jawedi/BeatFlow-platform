package tn.ensi.psm.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import tn.ensi.psm.dto.AuthResponse;
import tn.ensi.psm.dto.LoginRequest;
import tn.ensi.psm.dto.RegisterRequest;
import tn.ensi.psm.entity.Role;
import tn.ensi.psm.entity.User;
import tn.ensi.psm.repository.RoleRepository;
import tn.ensi.psm.repository.UserRepository;
import tn.ensi.psm.security.JwtUtil;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final EmailService emailService;

    public void register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException("Cet email est déjà utilisé");
        }

        Role collaborateur = roleRepository.findByLibelle("COLLABORATEUR")
                .orElseThrow(() -> new IllegalStateException("Rôle COLLABORATEUR absent de la base"));

        User user = new User();
        user.setNom(request.nom());
        user.setPrenom(request.prenom());
        user.setEmail(request.email());
        user.setTel(request.tel());
        user.setPassword(passwordEncoder.encode(request.password()));   // jamais en clair !
        user.getRoles().add(collaborateur);

        userRepository.save(user);
        emailService.notifyAdminNewUser(user);
    }

    public AuthResponse login(LoginRequest request) {
        // Lève BadCredentialsException si l'email ou le mot de passe est faux
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password()));

        UserDetails userDetails = (UserDetails) auth.getPrincipal();
        User user = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();

        String token = jwtUtil.generateToken(userDetails);
        var roles = user.getRoles().stream().map(Role::getLibelle).toList();

        return new AuthResponse(token, user.getEmail(), user.getNom(), user.getPrenom(), roles);
    }
}