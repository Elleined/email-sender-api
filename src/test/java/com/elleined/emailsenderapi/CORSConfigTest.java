package com.elleined.emailsenderapi;

import com.elleined.emailsenderapi.config.CORSConfig;
import org.junit.jupiter.api.Test;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CORSConfigTest {

    private static class TestCorsRegistry extends CorsRegistry {
        @Override
        public Map<String, CorsConfiguration> getCorsConfigurations() {
            return super.getCorsConfigurations();
        }
    }

    @Test
    void addCorsMappings_ConfiguresAllowedOriginsPostMethodAndMaxAge() {
        List<String> allowedOrigins = List.of("https://example.com", "http://localhost:3000");
        List<String> allowedMethods = List.of("POST");
        CORSConfig corsConfig = new CORSConfig(allowedOrigins, allowedMethods);
        TestCorsRegistry registry = new TestCorsRegistry();

        corsConfig.addCorsMappings(registry);

        Map<String, CorsConfiguration> configurations = registry.getCorsConfigurations();
        assertThat(configurations).containsKey("/**");

        CorsConfiguration configuration = configurations.get("/**");
        assertThat(configuration.getAllowedOrigins()).containsExactly("https://example.com", "http://localhost:3000");
        assertThat(configuration.getAllowedMethods()).containsExactly("POST");
        assertThat(configuration.getMaxAge()).isEqualTo(3600L);
    }

    @Test
    void addCorsMappings_RejectsDisallowedOriginAndNonPostMethods() {
        CORSConfig corsConfig = new CORSConfig(List.of("https://trusted.example.com"), List.of("POST"));
        TestCorsRegistry registry = new TestCorsRegistry();

        corsConfig.addCorsMappings(registry);

        CorsConfiguration configuration = registry.getCorsConfigurations().get("/**");
        assertThat(configuration.checkOrigin("https://trusted.example.com")).isEqualTo("https://trusted.example.com");
        assertThat(configuration.checkOrigin("https://untrusted.example.com")).isNull();
        assertThat(configuration.getAllowedMethods()).doesNotContain("GET", "PUT", "DELETE", "PATCH");
    }

    @Test
    void addCorsMappings_TrimsWhitespaceAndFiltersBlankEntries() {
        CORSConfig corsConfig = new CORSConfig(
                List.of(" https://example.com ", "", "   ", "http://localhost:3000"),
                List.of(" POST ", " ")
        );
        TestCorsRegistry registry = new TestCorsRegistry();

        corsConfig.addCorsMappings(registry);

        CorsConfiguration configuration = registry.getCorsConfigurations().get("/**");
        assertThat(configuration.getAllowedOrigins()).containsExactly("https://example.com", "http://localhost:3000");
        assertThat(configuration.getAllowedMethods()).containsExactly("POST");
    }
}
