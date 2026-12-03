package com.staysphere.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * MVC configuration.
 *
 * CORS is handled exclusively by the {@code CorsConfigurationSource} bean in
 * {@link SecurityConfig}, which Spring Security's {@code CorsFilter} applies
 * before any servlet filter or MVC handler. Registering a second CORS mapping
 * here via {@code addCorsMappings} would produce duplicate
 * {@code Access-Control-Allow-Origin} headers and break preflight responses.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {
    // CORS is owned by SecurityConfig.corsConfigurationSource().
    // Do not add addCorsMappings() here.
}
