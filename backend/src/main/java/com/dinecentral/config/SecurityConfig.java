package com.dinecentral.config;

import com.dinecentral.auth.JwtAuthFilter;
import com.dinecentral.auth.JwtProperties;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableMethodSecurity // allows @PreAuthorize("hasRole('MANAGER')") on methods later
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(); // salted, deliberately slow
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, JwtAuthFilter jwtFilter) throws Exception {
        http
                // CSRF protection defends cookie-based sessions. We use no cookies: the token is
                // sent explicitly in a header, which another site cannot make a browser do.
                .csrf(AbstractHttpConfigurer::disable)
                // CORS: the website may be hosted on another address (Vercel), see corsConfigurationSource.
                .cors(org.springframework.security.config.Customizer.withDefaults())
                // STATELESS: the server keeps no session; every request proves itself via the JWT.
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Streaming (SSE) responses re-enter the filter chain when they finish (ASYNC dispatch) and
                        // on errors. The ORIGINAL request was already authorised, so let those follow-ups through.
                        .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ASYNC, jakarta.servlet.DispatcherType.ERROR).permitAll()
                        // Public: browsing the menu, signing up/in, docs, health.
                        .requestMatchers("/api/auth/register", "/api/auth/login", "/api/auth/google").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/config").permitAll()
                        .requestMatchers(HttpMethod.GET,
                                "/api/hello", "/api/categories", "/api/menu-items/**", "/api/branches", "/api/search/**").permitAll()
                        // The chat WebSocket: browsers cannot send an Authorization header on a WebSocket, so the login
                        // token travels in the first message instead and ChatWebSocketHandler verifies it (see its comment).
                        .requestMatchers("/ws/chat").permitAll()
                        .requestMatchers("/actuator/health", "/swagger-ui.html", "/swagger-ui/**",
                                "/v3/api-docs/**").permitAll()
                        // Role-locked areas. Managers may enter every area; everyone else only their own.
                        .requestMatchers("/api/kitchen/**").hasAnyRole("KITCHEN", "MANAGER")
                        .requestMatchers("/api/counter/**").hasAnyRole("STAFF", "MANAGER")
                        .requestMatchers("/api/manager/**").hasRole("MANAGER")
                        .requestMatchers("/api/rider/**").hasRole("RIDER")
                        // Kitchen and counter staff use the time clock and see their own shifts (managers have no single branch to clock in at).
                        .requestMatchers("/api/me/clock/**", "/api/me/shifts").hasAnyRole("KITCHEN", "STAFF")
                        // The website's own pages and files (served by this app in production, see SpaConfig).
                        // GET only, and never anything under /api, /ws or /actuator.
                        .requestMatchers(request -> "GET".equals(request.getMethod()) && isWebsitePath(request.getRequestURI())).permitAll()
                        // DENY BY DEFAULT: everything else needs a valid login. Forgetting to
                        // list a new endpoint fails safe (locked), not open.
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        // Not logged in -> 401
                        .authenticationEntryPoint((req, res, ex) -> writeProblem(res, 401, "Authentication required"))
                        // Logged in but role not allowed -> 403
                        .accessDeniedHandler((req, res, ex) -> writeProblem(res, 403, "You do not have access to this resource")))
                // Our filter must run before Spring's default login filter.
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /** Which other websites' pages may call the API from a browser: only ours. No cookies are involved. */
    @Bean
    public org.springframework.web.cors.CorsConfigurationSource corsConfigurationSource(AllowedOrigins origins) {
        var cors = new org.springframework.web.cors.CorsConfiguration();
        cors.setAllowedOrigins(origins.list());
        cors.setAllowedMethods(java.util.List.of("GET", "POST", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(java.util.List.of("Authorization", "Content-Type"));
        cors.setMaxAge(3600L); // browsers may remember the answer for an hour
        var source = new org.springframework.web.cors.UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cors);
        return source;
    }

    private static boolean isWebsitePath(String path) {
        return !path.startsWith("/api") && !path.startsWith("/ws") && !path.startsWith("/actuator") && !path.contains("..") && !path.contains(";");
    }

    private static void writeProblem(HttpServletResponse res, int status, String detail) throws java.io.IOException {
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        res.getWriter().write("{\"status\":" + status + ",\"detail\":\"" + detail + "\"}");
    }
}
