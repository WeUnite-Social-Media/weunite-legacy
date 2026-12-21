package com.weunite.api.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * HTTP security for the API.
 *
 * <p>This filter chain only decides what is public and what is admin-only. Everything else requires
 * a valid token, and the identity of the caller always comes from that token: handlers use
 * {@code @CurrentUserId} and declare their own rules with {@code @PreAuthorize}. Do not add
 * per-route {@code authenticated()} matchers here; they only restate the default.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

  public static final String ADMIN_ROLE = "ADMIN";

  @Bean
  public SecurityFilterChain securityFilterChain(
      HttpSecurity http, JwtAuthenticationConverter jwtAuthenticationConverter) throws Exception {
    http.cors(Customizer.withDefaults())
        .csrf(csrf -> csrf.disable())
        .authorizeHttpRequests(
            authorize ->
                authorize
                    // Infrastructure
                    .requestMatchers("/ws", "/ws/**", "/uploads/**")
                    .permitAll()
                    .requestMatchers("/swagger-ui/**", "/v3/api-docs/**", "/swagger-ui.html")
                    .permitAll()
                    .requestMatchers(HttpMethod.GET, "/actuator/health")
                    .permitAll()

                    // Auth
                    .requestMatchers(
                        HttpMethod.POST,
                        "/api/auth/login",
                        "/api/auth/signup",
                        "/api/auth/signup/company",
                        "/api/auth/verify-email/{email}",
                        "/api/auth/send-reset-password",
                        "/api/auth/verify-reset-token/{email}",
                        "/api/auth/reset-password/{token}")
                    .permitAll()

                    // Public reads
                    .requestMatchers(
                        HttpMethod.GET,
                        "/api/user/username/{username}",
                        "/api/user/id/{id}",
                        "/api/user/search",
                        "/api/posts/get",
                        "/api/posts/get/{postId}",
                        "/api/posts/get/user/{userId}",
                        "/api/likes/get/{userId}",
                        "/api/likes/get/{userId}/page",
                        "/api/comment/get",
                        "/api/comment/get/**",
                        "/api/follow/followers/{userId}",
                        "/api/follow/followers/{userId}/count",
                        "/api/follow/following/{userId}",
                        "/api/follow/following/{userId}/count",
                        "/api/follow/get/{followerId}/{followedId}",
                        "/api/opportunities/get",
                        "/api/opportunities/get/{opportunityId}",
                        "/api/opportunities/get/company/{companyId}",
                        "/api/opportunities/skills",
                        "/api/reports/count/{entityId}/{type}")
                    .permitAll()

                    // Admin only. Controllers repeat this with @PreAuthorize.
                    .requestMatchers("/api/admin/**")
                    .hasRole(ADMIN_ROLE)
                    .requestMatchers(
                        HttpMethod.GET,
                        "/api/reports/pending",
                        "/api/reports/all",
                        "/api/reports/status/{status}")
                    .hasRole(ADMIN_ROLE)
                    .anyRequest()
                    .authenticated())
        .oauth2ResourceServer(
            oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)))
        .sessionManagement(
            session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
    return http.build();
  }
}
