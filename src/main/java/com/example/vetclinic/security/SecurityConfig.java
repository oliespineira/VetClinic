package com.example.vetclinic.security;

import org.springframework.boot.autoconfigure.security.servlet.PathRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.csrf.CsrfException;

/**
 * Two security setups, one per kind of client.
 *
 * 1. The REST API (/api/**): HTTP Basic (email + password on every request), no sessions.
 *    CSRF protection is off because there are no cookies a malicious site could abuse.
 *    Coarse rules per URL live here; fine rules ("only a surgeon operates") live in the
 *    services, where they are unit tested and cannot be skipped.
 *
 * 2. The web pages: our own login form and a session cookie. Because the browser sends that
 *    cookie automatically, CSRF protection stays ON; Thymeleaf adds the token to every form.
 *
 * Swagger UI and the API description are public so the API can be explored in a browser;
 * every request Swagger sends to /api still needs a login, given once with the Authorize
 * button (see OpenApiConfig).
 *
 * The H2 console gives direct access to the whole database, so only a logged-in clinic
 * manager can open it. Otherwise anyone could read or change the data without an account.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    @Order(1)
    public SecurityFilterChain apiSecurity(HttpSecurity http) throws Exception {
        http
                .securityMatcher("/api/**")
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/audit/**").hasRole("CLINIC_MANAGER")
                        .requestMatchers("/api/employees/**").hasRole("CLINIC_MANAGER")
                        .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults());
        return http.build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain webSecurity(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/login", "/error", "/css/**", "/js/**", "/img/**", "/fonts/**").permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers(PathRequest.toH2Console()).hasRole("CLINIC_MANAGER")
                        .requestMatchers("/staff/**", "/audit/**", "/finance/**").hasRole("CLINIC_MANAGER")
                        .anyRequest().authenticated())
                // The H2 console is a separate tool with its own forms and frames
                .csrf(csrf -> csrf.ignoringRequestMatchers(PathRequest.toH2Console()))
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
                .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/", true).permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/login?logout"))
                .exceptionHandling(ex -> ex.accessDeniedHandler(webAccessDeniedHandler()));
        return http.build();
    }

    /**
     * A form older than the session (left open too long, or the app was restarted) has an
     * out-of-date CSRF token. That is not a missing permission, so send the user back to sign
     * in instead of showing "this page is not for your role". Real permission errors still get
     * the normal 403 page.
     */
    private static AccessDeniedHandler webAccessDeniedHandler() {
        AccessDeniedHandler standard = new AccessDeniedHandlerImpl();
        return (request, response, denied) -> {
            if (denied instanceof CsrfException) {
                response.sendRedirect(request.getContextPath() + "/login?expired");
            } else {
                standard.handle(request, response, denied);
            }
        };
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
