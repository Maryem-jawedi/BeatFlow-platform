package tn.ensi.psm.security;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())                       // inutile : on n'utilise pas de cookies de session
            .cors(Customizer.withDefaults())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(e -> e
                // 401 : pas de token, token invalide ou expiré
                .authenticationEntryPoint((req, res, ex) -> {
                    Object raison = req.getAttribute(JwtAuthFilter.AUTH_ERROR_ATTR);
                    String detail = raison != null ? raison.toString() : "Non authentifié";
                    log.warn("[401] {} {} -> {} (header reçu : {})", req.getMethod(), req.getRequestURI(),
                            detail, JwtAuthFilter.describeHeader(req.getHeader("Authorization")));
                    writeJsonError(res, HttpStatus.UNAUTHORIZED, "Authentification requise", detail);
                })
                // 403 : authentifié mais rôle insuffisant (ex. COLLABORATEUR qui fait un PUT/DELETE).
                // On écrit la réponse directement (pas de sendError) pour éviter le forward vers /error
                // qui, sans JWT, était re-traité en anonyme et transformait le 403 en 401.
                .accessDeniedHandler((req, res, ex) -> {
                    var user = SecurityContextHolder.getContext().getAuthentication();
                    String detail = user == null ? "?" : user.getName() + " " + user.getAuthorities();
                    log.warn("[403] {} {} -> refusé pour {}", req.getMethod(), req.getRequestURI(), detail);
                    writeJsonError(res, HttpStatus.FORBIDDEN,
                            "Accès refusé : action réservée à l'administrateur", "Connecté en tant que " + detail);
                }))
            .authorizeHttpRequests(auth -> auth
                // La page d'erreur interne de Spring Boot ne doit jamais masquer le vrai statut par un 401
                .requestMatchers("/error").permitAll()
                .requestMatchers("/api/auth/**").permitAll()
                // Portail de l'artiste : pas de compte, l'accès se fait par la clé secrète du lien
                .requestMatchers("/api/portail/**").permitAll()
                // Créer / régénérer le lien de partage : réservé à l'administrateur
                .requestMatchers(HttpMethod.POST, "/api/projets/*/portail").hasRole("ADMIN")
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/clients/**", "/api/projets/**")
                    .hasAnyRole("ADMIN", "COLLABORATEUR")
                .requestMatchers(HttpMethod.POST, "/api/clients/**", "/api/projets/**")
                    .hasAnyRole("ADMIN", "COLLABORATEUR")
                .requestMatchers(HttpMethod.PUT, "/api/clients/**", "/api/projets/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/clients/**", "/api/projets/**").hasRole("ADMIN")
                .requestMatchers("/api/users/**").hasRole("ADMIN")
                .requestMatchers("/api/**").authenticated()
                // Tout le reste = l'interface Angular (index.html, JS, CSS, images) : publique.
                // La protection des pages se fait côté Angular (AuthGuard) et surtout côté API ci-dessus.
                .anyRequest().permitAll())
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    private static void writeJsonError(HttpServletResponse res, HttpStatus status, String message, String raison)
            throws IOException {
        res.setStatus(status.value());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding(StandardCharsets.UTF_8.name());
        res.getWriter().write("{\"status\":" + status.value()
                + ",\"message\":\"" + json(message) + "\""
                + ",\"raison\":\"" + json(raison) + "\"}");
    }

    private static String json(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    /**
     * Origines autorisées à appeler l'API depuis un autre site (CORS).
     * - En développement : Angular sur http://localhost:4200 (app.cors.allowed-origins, modifiable par APP_CORS_ALLOWED_ORIGINS).
     * - Sur Railway : l'adresse publique du service (RAILWAY_PUBLIC_DOMAIN, fournie par Railway) est ajoutée automatiquement.
     * En production, le site et l'API sont à la même adresse : grâce à server.forward-headers-strategy=framework,
     * Spring connaît sa vraie adresse https derrière le proxy et ne traite plus ces requêtes comme du CORS.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins:http://localhost:4200}") List<String> origines,
            @Value("${RAILWAY_PUBLIC_DOMAIN:}") String domaineRailway) {
        List<String> autorisees = new ArrayList<>(origines);
        if (!domaineRailway.isBlank()) {
            autorisees.add("https://" + domaineRailway.trim());
        }
        log.info("CORS : origines autorisées {}", autorisees);

        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(autorisees);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }
}