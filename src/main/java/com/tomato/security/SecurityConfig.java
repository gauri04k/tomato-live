package com.tomato.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
            .csrf(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)

            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )

            .authorizeHttpRequests(auth -> auth

                // Public endpoints
                .requestMatchers(
                    "/api/auth/**",
                    "/api/eval/**",
                    "/api/payments/webhook",
                    "/docs",
                    "/docs/**",
                    "/swagger-ui/**",
                    "/v3/api-docs/**",
                    "/actuator/health"
                ).permitAll()

                // Order creation
                .requestMatchers(HttpMethod.POST, "/api/orders")
                    .hasAnyRole("CUSTOMER", "ADMIN")

                // Dispatch
                .requestMatchers(HttpMethod.POST, "/api/orders/*/dispatch")
                    .hasAnyRole("RESTAURANT", "ADMIN")

                // Order status
                .requestMatchers(HttpMethod.POST, "/api/orders/*/status")
                    .hasAnyRole("RESTAURANT", "RIDER", "ADMIN")

                // Rider location
                .requestMatchers(HttpMethod.POST, "/api/riders/*/location")
                    .hasAnyRole("RIDER", "ADMIN")

                // Rider offers
                .requestMatchers(HttpMethod.GET, "/api/riders/*/offers")
                    .hasAnyRole("RIDER", "ADMIN")

                // Accept offer
                .requestMatchers(HttpMethod.POST, "/api/riders/*/offers/*/accept")
                    .hasAnyRole("RIDER", "ADMIN")

                // Order details and tracking
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/orders/*",
                    "/api/orders/*/track"
                ).hasAnyRole("CUSTOMER", "RESTAURANT", "RIDER", "ADMIN")

                // Support assistant
                .requestMatchers("/api/support/**").authenticated()

                // Everything else
                .anyRequest().authenticated()
            )

            .addFilterBefore(
                jwtAuthFilter,
                UsernamePasswordAuthenticationFilter.class
            );

        return http.build();
    }
}