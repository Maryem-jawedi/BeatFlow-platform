package tn.ensi.psm.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;

/**
 * Sert l'application Angular embarquée dans le jar (classpath:/static).
 *
 * Angular gère lui-même ses routes (/accueil, /clients, ...). Si l'utilisateur rafraîchit la page
 * ou ouvre directement un lien, le navigateur demande "/clients" au serveur : ce fichier n'existe pas,
 * donc on renvoie index.html et c'est Angular qui affiche la bonne page (ou sa page 404).
 * Les adresses /api/** ne sont jamais redirigées : une API inconnue reste une vraie 404.
 */
@Configuration
public class SpaConfig implements WebMvcConfigurer {

    private static final String INDEX = "static/index.html";

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/")
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String resourcePath, Resource location) throws IOException {
                        Resource requested = location.createRelative(resourcePath);
                        if (requested.exists() && requested.isReadable()) {
                            return requested;                       // un vrai fichier : JS, CSS, image...
                        }
                        if (resourcePath.startsWith("api/")) {
                            return null;                            // API inconnue -> 404
                        }
                        Resource index = new ClassPathResource(INDEX);
                        return index.exists() ? index : null;       // route Angular -> index.html
                    }
                });
    }
}
