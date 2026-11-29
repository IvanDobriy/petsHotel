package ru.otus.ai.danilchenko.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;
import ru.otus.ai.danilchenko.common.exception.ErrorResponse;

@Configuration(proxyBeanMethods = false)
@SecurityScheme(name = "bearer", type = SecuritySchemeType.HTTP, scheme = "bearer")
public class ApiSecurity {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain apiFilterChain(HttpSecurity http, AuthService auth, ObjectMapper json) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, ex) -> {
                            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
                            error(json, request, response, 401, "Authentication required");
                        })
                        .accessDeniedHandler((request, response, ex) -> error(json, request, response, 403, "Access denied")))
                .addFilterBefore(new BearerFilter(auth), AnonymousAuthenticationFilter.class)
                .authorizeHttpRequests(rules -> rules
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/token").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/services", "/api/v1/rooms", "/api/v1/rooms/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/reports/bookings/*/timeline",
                                "/api/v1/reports/owners/*/wallet-timeline", "/api/v1/owners/*/service-orders",
                                "/api/v1/owners/*/service-orders/*").authenticated()
                        .requestMatchers("/api/v1/owners/*/wallet/**", "/api/v1/bookings/*/status-history",
                                "/api/v1/bookings/*/payments").authenticated()
                        .requestMatchers("/api/v1/owners/**", "/api/v1/services/**", "/api/v1/pets/**",
                                "/api/v1/bookings/**", "/api/v1/rooms/**", "/api/v1/reports/**").hasRole("STAFF")
                        .anyRequest().permitAll())
                .build();
    }

    private static void error(ObjectMapper json, HttpServletRequest request, HttpServletResponse response,
                              int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        json.writeValue(response.getOutputStream(), new ErrorResponse(Instant.now(), status, message,
                request.getRequestURI(), Map.of()));
    }

    private static class BearerFilter extends OncePerRequestFilter {
        private final AuthService auth;

        BearerFilter(AuthService auth) {
            this.auth = auth;
        }

        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                throws ServletException, IOException {
            String header = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (header != null && header.regionMatches(true, 0, "Bearer ", 0, 7)) {
                String token = header.substring(7);
                if (token.matches("[A-Za-z0-9_-]{43}")) {
                    auth.authenticate(token).ifPresent(actor -> {
                        var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + actor.role().name()));
                        var context = SecurityContextHolder.createEmptyContext();
                        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(actor, null, authorities));
                        SecurityContextHolder.setContext(context);
                    });
                }
            }
            chain.doFilter(request, response);
        }
    }
}
