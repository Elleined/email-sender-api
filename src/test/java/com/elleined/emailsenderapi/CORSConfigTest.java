package com.elleined.emailsenderapi;

import com.elleined.emailsenderapi.config.CORSConfig;
import org.junit.jupiter.api.Test;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;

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
        String[] allowedOrigins = {"https://example.com", "http://localhost:3000"};
        CORSConfig corsConfig = new CORSConfig(allowedOrigins);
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
        CORSConfig corsConfig = new CORSConfig(new String[]{"https://trusted.example.com"});
        TestCorsRegistry registry = new TestCorsRegistry();

        corsConfig.addCorsMappings(registry);

        CorsConfiguration configuration = registry.getCorsConfigurations().get("/**");
        assertThat(configuration.checkOrigin("https://trusted.example.com")).isEqualTo("https://trusted.example.com");
        assertThat(configuration.checkOrigin("https://untrusted.example.com")).isNull();
        assertThat(configuration.getAllowedMethods()).doesNotContain("GET", "PUT", "DELETE", "PATCH");
    }
}
