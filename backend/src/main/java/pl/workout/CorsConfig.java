package pl.workout;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Lista dozwolonych originów frontendu: zmienna APP_CORS_ALLOWED_ORIGINS (rozdzielona przecinkami). */
@Configuration
class CorsConfig implements WebMvcConfigurer {
    private final String[] origins;

    CorsConfig(@Value("${app.cors.allowed-origins:http://localhost:5173}") String[] origins) {
        this.origins = origins;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**").allowedOrigins(origins).allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE");
    }
}
