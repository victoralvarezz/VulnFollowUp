package es.dam.vulnfollowup.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationEntryPoint;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import jakarta.servlet.DispatcherType;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        CookieCsrfTokenRepository tokens = new CookieCsrfTokenRepository();
        tokens.setCookieCustomizer(cookie -> cookie.sameSite("Strict"));
        BasicAuthenticationEntryPoint noAutenticado = new BasicAuthenticationEntryPoint();
        noAutenticado.setRealmName("VulnFollowUp");

        http
                .csrf(csrf -> csrf.csrfTokenRepository(tokens))
                .requestCache(cache -> cache.disable())
                .exceptionHandling(errores -> errores.authenticationEntryPoint(noAutenticado))

                .authorizeHttpRequests(auth -> auth

                        // Permito que se devuelvan los errores del servidor
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()

                        .requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/login").authenticated()

                        .requestMatchers(HttpMethod.GET, "/api/**")
                        .hasAnyRole("ADMIN", "ANALYST", "VIEWER")

                        .requestMatchers("/api/proveedores/**")
                        .hasRole("ADMIN")

                        .requestMatchers(HttpMethod.POST, "/api/informes")
                        .hasAnyRole("ADMIN", "ANALYST")

                        .requestMatchers("/api/activos/**",
                                "/api/vulnerabilidades/**",
                                "/api/valoraciones/**")
                        .hasAnyRole("ADMIN", "ANALYST")

                        .anyRequest().denyAll()
                )

                .httpBasic(basic -> basic.authenticationEntryPoint(noAutenticado))
                .formLogin(login -> login.loginPage("/api/auth/login")
                        .loginProcessingUrl("/api/auth/login")
                        .successHandler((request, response, authentication) -> response.setStatus(204))
                        .failureHandler((request, response, error) -> response.sendError(401)))
                .logout(logout -> logout.logoutUrl("/api/auth/logout")
                        .logoutSuccessHandler((request, response, authentication) -> response.setStatus(204)));

        return http.build();
    }
}
