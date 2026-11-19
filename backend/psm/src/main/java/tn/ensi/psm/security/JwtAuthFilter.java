package tn.ensi.psm.security;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.SignatureException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    /** Attribut de requête contenant la raison de l'échec d'authentification (lu par l'entry point 401). */
    public static final String AUTH_ERROR_ATTR = "tn.ensi.psm.authError";

    private final JwtUtil jwtUtil;
    private final UserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        String header = request.getHeader("Authorization");
        String reason = authenticate(header, request);

        if (reason != null) {
            request.setAttribute(AUTH_ERROR_ATTR, reason);
            log.debug("[AUTH] {} {} -> non authentifié : {} (header reçu : {})",
                    request.getMethod(), request.getRequestURI(), reason, describeHeader(header));
        }
        chain.doFilter(request, response);
    }

    /** Authentifie la requête à partir du header ; renvoie null si OK, sinon la raison de l'échec. */
    private String authenticate(String header, HttpServletRequest request) {
        if (header == null || header.isBlank()) {
            return "Header 'Authorization' absent (dans Postman : onglet Authorization -> Bearer Token)";
        }
        if (!header.startsWith("Bearer ")) {
            return "Le header 'Authorization' doit commencer par 'Bearer ' (reçu : '" + preview(header) + "')";
        }
        String token = header.substring(7).trim();
        if (token.isEmpty()) {
            return "Token vide après 'Bearer '";
        }
        if (token.regionMatches(true, 0, "Bearer", 0, 6)) {
            return "'Bearer' en double : coller uniquement le token, Postman ajoute 'Bearer' tout seul";
        }
        if (token.startsWith("\"") || token.endsWith("\"")) {
            return "Le token est entouré de guillemets : le coller sans les \"";
        }

        try {
            String email = jwtUtil.extractUsername(token);
            UserDetails userDetails = userDetailsService.loadUserByUsername(email);
            if (!jwtUtil.isTokenValid(token, userDetails)) {
                return "Le token ne correspond pas à l'utilisateur " + email;
            }
            var auth = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(auth);
            log.debug("[AUTH] {} {} -> authentifié : {} {}",
                    request.getMethod(), request.getRequestURI(), email, userDetails.getAuthorities());
            return null;
        } catch (ExpiredJwtException e) {
            return "Token expiré : se reconnecter pour en obtenir un nouveau";
        } catch (SignatureException e) {
            return "Signature invalide : token généré par un autre serveur / une autre clé (app.jwt.secret)";
        } catch (MalformedJwtException e) {
            return "Token mal formé (copie incomplète ou caractères en trop ?)";
        } catch (UsernameNotFoundException e) {
            return "L'utilisateur du token n'existe plus en base (base réinitialisée ?) : se reconnecter";
        } catch (JwtException | IllegalArgumentException e) {
            return "Token invalide : " + e.getMessage();
        }
    }

    /** Décrit le header sans jamais afficher le token complet dans les logs. */
    static String describeHeader(String header) {
        if (header == null) return "aucun";
        return "'" + preview(header) + "' (" + header.length() + " caractères)";
    }

    private static String preview(String s) {
        return s.length() <= 20 ? s : s.substring(0, 20) + "...";
    }
}
