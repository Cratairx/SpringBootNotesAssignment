package org.example.springbootnotesassignment.config;

import jakarta.servlet.http.HttpSession;
import org.example.springbootnotesassignment.model.AppUser;
import org.example.springbootnotesassignment.repository.AppUserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // Körs när någon har loggat in med Microsoft eller Google
    @Bean
    public AuthenticationSuccessHandler oauthSuccessHandler(AppUserRepository repo) {
        return (request, response, authentication) -> {
            OAuth2AuthenticationToken token = (OAuth2AuthenticationToken) authentication;
            String provider = token.getAuthorizedClientRegistrationId(); // "azure" eller "google"
            OidcUser oidcUser = (OidcUser) token.getPrincipal();

            // Google skickar inte preferred_username, så där används e-posten
            String username = "google".equals(provider)
                    ? oidcUser.getEmail()
                    : oidcUser.getPreferredUsername();

            // Skapa användaren i databasen första gången
            AppUser user = repo.findByUsername(username).orElseGet(() -> {
                AppUser u = new AppUser();
                u.setUsername(username);
                u.setPassword("OAUTH-USER"); // inget riktigt lösenord
                u.setRole("USER");
                return repo.save(u);
            });

            // Samma session-värden som vanliga inloggningen
            HttpSession session = request.getSession();
            session.setAttribute("username", user.getUsername());
            session.setAttribute("role", user.getRole());

            response.sendRedirect("ADMIN".equals(user.getRole()) ? "/adminpage" : "/success");
        };
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http,
                                           AuthenticationSuccessHandler oauthSuccessHandler) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/style.css").permitAll()
                        .requestMatchers("/", "/register", "/success", "/login", "/notes", "/shownotes",
                                "/editnote", "/delete", "/adminpage", "/showUserNotes", "/changepassword",
                                "/adminnotes", "/adminchangepassword", "/privacy").permitAll()
                        .anyRequest().authenticated()
                )
                .oauth2Login(oauth -> oauth
                        .loginPage("/login")
                        .successHandler(oauthSuccessHandler)
                )
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .csrf(AbstractHttpConfigurer::disable);
        return http.build();
    }
}