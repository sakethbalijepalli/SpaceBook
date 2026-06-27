package com.spacebook.config;

import com.spacebook.security.JwtAuthenticationFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Configures HTTP security, including the JWT filter, CORS, and public endpoint rules.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final List<String> corsAllowedOrigins;

    /**
     * Creates a security configuration with the configured CORS origins.
     *
     * @param corsAllowedOrigins the comma-separated list of allowed CORS origins
     */
    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter,
            @Value("${spacebook.cors.allowed-origins:http://localhost:3000}") String corsAllowedOrigins) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.corsAllowedOrigins = Arrays.stream(corsAllowedOrigins.split(","))
                .map(String::trim)
                .filter(o -> !o.isBlank())
                .collect(Collectors.toList());
    }

    /**
     * Configures the application's security filter chain.
     *
     * @return the configured security filter chain
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // Allow H2 console
                .requestMatchers("/h2-console/**").permitAll()
                // Auth endpoints (strip context-path relative)
                .requestMatchers("/auth/**").permitAll()
                // Razorpay webhook — no JWT auth, authenticated via HMAC signature
                .requestMatchers("/webhooks/**").permitAll()
                // Public read-only Space endpoints
                .requestMatchers(HttpMethod.GET, "/spaces").permitAll()
                .requestMatchers(HttpMethod.GET, "/spaces/{id}").permitAll()
                .requestMatchers(HttpMethod.GET, "/spaces/{id}/availability").permitAll()
                .requestMatchers(HttpMethod.GET, "/spaces/{spaceId}/reviews").permitAll()
                // Admin moderation endpoints — also guarded per-method via @PreAuthorize
                .requestMatchers("/admin/**").hasRole("ADMIN")
                // Any other requests require authentication
                .anyRequest().authenticated()
            );

        // Required to display H2 console frame properly in browser
        http.headers(headers -> headers.frameOptions(frameOptions -> frameOptions.disable()));

        http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /**
     * Creates the application's CORS configuration source.
     *
     * @return the configured CORS source for all request paths
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(corsAllowedOrigins);
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
        configuration.setAllowedHeaders(Arrays.asList("Authorization", "Content-Type", "Cache-Control", "Accept", "Cookie"));
        configuration.setExposedHeaders(Arrays.asList("Authorization", "Set-Cookie"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
