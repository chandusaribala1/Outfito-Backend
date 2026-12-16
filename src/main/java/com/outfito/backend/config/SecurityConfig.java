package com.outfito.backend.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.outfito.backend.dto.ApiError;
import com.outfito.backend.security.CustomUserDetailsService;
import java.time.Instant;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfig {
  @Bean
  PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  DaoAuthenticationProvider daoAuthenticationProvider(
      CustomUserDetailsService users, PasswordEncoder passwordEncoder) {
    DaoAuthenticationProvider provider = new DaoAuthenticationProvider(users);
    provider.setPasswordEncoder(passwordEncoder);
    return provider;
  }

  @Bean
  AuthenticationManager authenticationManager(DaoAuthenticationProvider provider) {
    return new ProviderManager(provider);
  }

  @Bean
  SecurityFilterChain securityFilterChain(
      HttpSecurity http, DaoAuthenticationProvider provider, ObjectMapper mapper) throws Exception {
    http.csrf(
            csrf -> csrf.disable()) // SameSite=Lax blocks most cross-site posts; production should
        // enable CSRF protection.
        .cors(Customizer.withDefaults())
        // LEARNING NOTE: Sessions live in server memory, so a restart logs every user out.
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
        .authenticationProvider(provider)
        .exceptionHandling(
            e ->
                e.authenticationEntryPoint(
                        (request, response, ex) -> {
                          response.setStatus(401);
                          response.setContentType("application/json");
                          mapper.writeValue(
                              response.getOutputStream(),
                              new ApiError(
                                  Instant.now(),
                                  401,
                                  "Unauthorized",
                                  "A valid login is required.",
                                  request.getRequestURI(),
                                  java.util.Map.of()));
                        })
                    .accessDeniedHandler(
                        (request, response, ex) -> {
                          response.setStatus(403);
                          response.setContentType("application/json");
                          mapper.writeValue(
                              response.getOutputStream(),
                              new ApiError(
                                  Instant.now(),
                                  403,
                                  "Forbidden",
                                  "You do not have permission to do that.",
                                  request.getRequestURI(),
                                  java.util.Map.of()));
                        }))
        .authorizeHttpRequests(
            auth ->
                auth.requestMatchers(HttpMethod.OPTIONS, "/**")
                    .permitAll()
                    .requestMatchers("/api/auth/register", "/api/auth/login")
                    .permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/auth/logout")
                    .authenticated()
                    .requestMatchers(HttpMethod.POST, "/api/products/*/stock-notifications")
                    .hasRole("CUSTOMER")
                    .requestMatchers("/api/stock-notifications/**")
                    .hasRole("CUSTOMER")
                    .requestMatchers(HttpMethod.GET, "/api/products/**")
                    .access(
                        (authentication, context) -> {
                          var current = authentication.get();
                          boolean customerOrGuest =
                              !current.isAuthenticated()
                                  || current.getAuthorities().stream()
                                      .anyMatch(
                                          a ->
                                              a.getAuthority().equals("ROLE_CUSTOMER")
                                                  || a.getAuthority().equals("ROLE_ANONYMOUS"));
                          return new AuthorizationDecision(customerOrGuest);
                        })
                    .requestMatchers(HttpMethod.GET, "/api/pincode/**")
                    .permitAll()
                    .requestMatchers("/uploads/products/**")
                    .permitAll()
                    .requestMatchers(
                        "/internal/mock-payment/**",
                        "/swagger-ui/**",
                        "/swagger-ui.html",
                        "/v3/api-docs/**")
                    .permitAll()
                    .requestMatchers("/api/admin/**")
                    .hasRole("ADMIN")
                    .requestMatchers("/api/vendor/**")
                    .hasRole("VENDOR")
                    .requestMatchers("/api/orders/**", "/api/cart/**", "/api/wishlist/**")
                    .hasRole("CUSTOMER")
                    .anyRequest()
                    .authenticated());
    return http.build();
  }

  @Bean
  CorsConfigurationSource corsConfigurationSource(AppProperties properties) {
    CorsConfiguration c = new CorsConfiguration();
    c.setAllowedOrigins(List.of(properties.cors().allowedOrigins().split(",")));
    c.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
    c.setAllowedHeaders(List.of("Content-Type"));
    c.setAllowCredentials(true);
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", c);
    return source;
  }
}
