package com.taamsha.config;

import com.taamsha.security.JwtAuthenticationFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * Spring Security 6 configuration using the component-model (no WebSecurityConfigurerAdapter).
 *
 * Security model:
 *   - Stateless JWT (no sessions)
 *   - Public read endpoints for content browsing (GET)
 *   - Auth required for write operations and user-specific data
 *   - ADMIN role required for content management
 *   - Method-level @PreAuthorize for fine-grained control
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtFilter;

    @Value("${app.cors.allowed-origins}")
    private String allowedOriginsRaw;

    public SecurityConfig(JwtAuthenticationFilter jwtFilter) {
        this.jwtFilter = jwtFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)              // REST API — CSRF not needed
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth

                // ── Public endpoints ──────────────────────────────
                .requestMatchers(
                    "/auth/**",
                    "/actuator/health",
                    "/actuator/info",
                    "/v3/api-docs/**",
                    "/swagger-ui/**",
                    "/swagger-ui.html"
                ).permitAll()

                // Public GET: anyone can read history & content
                .requestMatchers(HttpMethod.GET, "/history/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/content/**").permitAll()

                // ── Authenticated: engagement actions ─────────────
                .requestMatchers("/content/*/like").authenticated()
                .requestMatchers("/content/*/bookmark").authenticated()

                // ── Admin: all write operations ───────────────────
                .requestMatchers(HttpMethod.POST,   "/content/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT,    "/content/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PATCH,  "/content/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/content/**").hasRole("ADMIN")

                .requestMatchers(HttpMethod.POST,   "/history/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT,    "/history/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PATCH,  "/history/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/history/**").hasRole("ADMIN")

                .requestMatchers("/users/**").hasRole("ADMIN")

                // Everything else requires authentication
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        // BCrypt with cost factor 12 — balances security and login latency
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        List<String> origins = Arrays.asList(allowedOriginsRaw.split(","));
        config.setAllowedOrigins(origins.stream().map(String::trim).toList());

        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "X-Requested-With"));
        config.setExposedHeaders(List.of("Authorization"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
