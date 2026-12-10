package babyshop.config;

import org.springframework.context.annotation.Bean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.HttpMethod;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import java.util.Arrays;
import java.util.List;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;

import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

import org.springframework.security.web.SecurityFilterChain;

import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.header.writers.StaticHeadersWriter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Value("${springdoc.api-docs.enabled:false}")
    private boolean swaggerEnabled;

    @Value("${app.cors.allowed-origins:}")
    private String allowedOrigins;

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(Arrays.stream(allowedOrigins.split(","))
                .map(String::trim).filter(origin -> !origin.isEmpty()).toList());
        config.setAllowedMethods(List.of("GET", "HEAD", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "Idempotency-Key"));
        config.setExposedHeaders(List.of("Content-Disposition", "Retry-After", "Location"));
        config.setAllowCredentials(false);
        config.setMaxAge(600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http

            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            
            .headers(headers -> headers

            	    .contentTypeOptions(options -> {})

            	    .frameOptions(frame -> frame.deny())

            	    .httpStrictTransportSecurity(hsts -> hsts
            	        .includeSubDomains(false)
            	        .maxAgeInSeconds(31536000)
            	    )

            	    .referrerPolicy(referrer -> referrer
            	        .policy(
            	            ReferrerPolicyHeaderWriter
            	                .ReferrerPolicy
            	                .STRICT_ORIGIN_WHEN_CROSS_ORIGIN
            	        )
            	    )

            	    .addHeaderWriter(
            	        new StaticHeadersWriter(
            	            "Permissions-Policy",
            	            "camera=(), microphone=(), geolocation=()"
            	        )
            	    )
            	)

            .csrf(csrf -> csrf.disable())

            .formLogin(form -> form.disable())

            .httpBasic(basic -> basic.disable())

            .sessionManagement(session -> session
                .sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS
                )
            )

            .authorizeHttpRequests(auth -> {
                if (swaggerEnabled) {
                    auth.requestMatchers(HttpMethod.GET, "/v3/api-docs", "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**").permitAll();
                } else {
                    auth.requestMatchers("/v3/api-docs", "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**").denyAll();
                }
                auth

                // ==================================
                // PUBLIC POST ENDPOINTS
                // ==================================

                .requestMatchers(

                    HttpMethod.POST,

                    "/api/auth/register",

                    "/api/auth/login",

                    "/api/auth/verify-email",

                    "/api/auth/resend-verification",

                    "/api/auth/forgot-password",

                    "/api/auth/reset-password",

                    "/api/custom-gift-box/calculate",
                    "/api/contact"

                ).permitAll()

                // ==================================
                // PUBLIC GET ENDPOINTS
                // ==================================

                .requestMatchers(

                    HttpMethod.GET,

                    "/actuator/health",

                    "/api/products",

                    "/api/products/**",

                    "/api/categories",

                    "/api/categories/**",

                    "/api/gift-boxes",

                    "/api/gift-boxes/**",

                    "/api/custom-gift-box/settings",

                    "/api/custom-gift-box/products",

                    "/uploads/products/**",

                    "/api/review-images/**",
                    "/api/site/settings",
                    "/api/site/campaign-band",
                    "/api/site/banners",
                    "/api/site/home-ready-images",
                    "/api/site/home-sections",
                    "/api/site/pages",
                    "/api/site/pages/*",
                    "/api/site/faqs",
                    "/api/site/social-links"

                ).permitAll()

                // ==================================
                // AUTHENTICATED ACCOUNT ENDPOINTS
                // ==================================

                .requestMatchers(

                    HttpMethod.POST,

                    "/api/auth/change-password"

                ).authenticated()

                // ==================================
                // ADMIN ENDPOINTS
                // ==================================

                .requestMatchers(

                    "/api/admin/**"

                ).hasRole("ADMIN")

                // ==================================
                // CUSTOMER ENDPOINTS
                // ==================================

                .requestMatchers(

                    "/api/customer/**"

                ).hasRole("CUSTOMER")

                // ==================================
                // DEFAULT SECURITY
                // ==================================

                .anyRequest().authenticated();
            })

            // ======================================
            // JWT AUTHENTICATION
            // ======================================

            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt
                    .jwtAuthenticationConverter(
                        jwtAuthenticationConverter()
                    )
                )
            );

        return http.build();
    }

    // ==========================================
    // JWT ROLE CONVERTER
    // ==========================================

    @Bean
    public JwtAuthenticationConverter
            jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter
                authoritiesConverter =
                    new JwtGrantedAuthoritiesConverter();

        authoritiesConverter
                .setAuthoritiesClaimName("role");

        authoritiesConverter
                .setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(
                authoritiesConverter
        );

        return converter;
    }
}