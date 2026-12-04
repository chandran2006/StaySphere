package com.staysphere.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.staysphere.security.JwtAuthenticationFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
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
import java.util.Map;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@Profile("!demo")
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthFilter;
    private final AuthenticationProvider authenticationProvider;
    private final ObjectMapper objectMapper;
    private final String allowedOrigins;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthFilter,
                          AuthenticationProvider authenticationProvider,
                          ObjectMapper objectMapper,
                          @Value("${cors.allowed-origins}") String allowedOrigins) {
        this.jwtAuthFilter = jwtAuthFilter;
        this.authenticationProvider = authenticationProvider;
        this.objectMapper = objectMapper;
        this.allowedOrigins = allowedOrigins;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .cors(Customizer.withDefaults())
            .exceptionHandling(ex -> ex
                    .authenticationEntryPoint((request, response, authException) ->
                            writeError(request.getHeader("Origin"), response, HttpServletResponse.SC_UNAUTHORIZED,
                                    "Authentication required or token expired"))
                    .accessDeniedHandler((request, response, deniedException) ->
                            writeError(request.getHeader("Origin"), response, HttpServletResponse.SC_FORBIDDEN,
                                    "Access denied: your role does not permit this action")))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers("/api/auth/login", "/api/auth/refresh", "/api/auth/signup",
                        "/api/auth/forgot-password", "/api/auth/reset-password",
                        "/api/auth/reset-password/verify", "/api/health").permitAll()
                .requestMatchers("/actuator/health", "/actuator/info").permitAll()
                .requestMatchers("/api/auth/me", "/api/auth/logout", "/api/auth/password").authenticated()
                // Admin-created accounts only: public self-registration goes to /api/auth/signup.
                .requestMatchers("/api/auth/register", "/api/admin/**", "/api/users/**",
                        "/api/audit-logs/**").hasRole("ADMIN")
                .requestMatchers("/api/dashboard/admin").hasRole("ADMIN")
                .requestMatchers("/api/dashboard/reception").hasAnyRole("ADMIN", "RECEPTION")
                .requestMatchers("/api/dashboard/housekeeping").hasAnyRole("ADMIN", "HOUSEKEEPING")
                .requestMatchers("/api/dashboard/purchase").hasAnyRole("ADMIN", "PURCHASE")
                .requestMatchers("/api/guests/**", "/api/bookings/**", "/api/check-ins/**",
                        "/api/check-outs/**", "/api/bills/**").hasAnyRole("ADMIN", "RECEPTION")
                .requestMatchers("/api/rooms/**", "/api/room-types/**")
                        .hasAnyRole("ADMIN", "RECEPTION", "HOUSEKEEPING")
                .requestMatchers("/api/housekeeping/**", "/api/maintenance/**")
                        .hasAnyRole("ADMIN", "HOUSEKEEPING")
                .requestMatchers("/api/amenities/**", "/api/inventory/**", "/api/vendors/**",
                        "/api/purchase-orders/**").hasAnyRole("ADMIN", "PURCHASE")
                .requestMatchers("/api/staff/**", "/api/reports/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authenticationProvider(authenticationProvider)
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(Arrays.stream(allowedOrigins.split(",")).map(String::trim).toList());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
        config.setExposedHeaders(List.of("Content-Disposition"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }

    private void writeError(String requestOrigin, HttpServletResponse response, int status, String message) throws java.io.IOException {
        if (response.getHeader("Access-Control-Allow-Origin") == null) {
            List<String> origins = Arrays.stream(allowedOrigins.split(",")).map(String::trim).toList();
            String origin = (requestOrigin != null && origins.contains(requestOrigin))
                    ? requestOrigin : origins.get(0);
            response.setHeader("Access-Control-Allow-Origin", origin);
            response.setHeader("Access-Control-Allow-Credentials", "true");
        }
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), Map.of(
                "status", status,
                "error", message,
                "timestamp", java.time.LocalDateTime.now().toString()));
    }
}
