package tn.iit.stages.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import tn.iit.stages.repository.UtilisateurRepository;
import tn.iit.stages.security.FiltreJwt;
import tn.iit.stages.security.JwtService;

@Configuration
public class SecurityConfig {

    /** API REST : approche stateless. Chaque requête porte son jeton JWT, aucune session n'est créée. */
    @Bean
    @Order(1)
    SecurityFilterChain filtresApi(HttpSecurity http, JwtService jwt,
                                   UserDetailsService utilisateurs) throws Exception {
        http
            .securityMatcher("/api/**")
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/connexion").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/entreprises").hasAnyRole("ETUDIANT", "ADMIN")
                .requestMatchers("/api/mon-profil", "/api/mon-stage/**").hasRole("ETUDIANT")
                .anyRequest().hasRole("ADMIN"))
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            .addFilterBefore(new FiltreJwt(jwt, utilisateurs), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /** Pages Thymeleaf : approche stateful, avec formulaire de connexion et session. */
    @Bean
    @Order(2)
    SecurityFilterChain filtresWeb(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/connexion", "/etudiant/**", "/fichiers/**", "/css/**", "/webjars/**", "/error").permitAll()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/encadrant/**").hasRole("ENSEIGNANT")
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/connexion")
                .usernameParameter("email")
                .passwordParameter("motDePasse")
                .defaultSuccessUrl("/", true)
                .failureUrl("/connexion?erreur"))
            .logout(logout -> logout
                .logoutUrl("/deconnexion")
                .logoutSuccessUrl("/connexion?deconnexion"));
        return http.build();
    }

    /** Les utilisateurs et leurs rôles viennent de la base de données. */
    @Bean
    UserDetailsService chargementUtilisateur(UtilisateurRepository utilisateurs) {
        return email -> utilisateurs.findByEmailIgnoreCase(email)
                .map(u -> User.withUsername(u.getEmail())
                        .password(u.getMotDePasse())
                        .roles(u.getRole().name())
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("Compte inconnu"));
    }

    @Bean
    PasswordEncoder encodeurMotDePasse() {
        return new BCryptPasswordEncoder();
    }

    /** Utilisé par l'API pour vérifier l'e-mail et le mot de passe avant de créer un jeton. */
    @Bean
    AuthenticationManager gestionnaireAuthentification(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }
}
