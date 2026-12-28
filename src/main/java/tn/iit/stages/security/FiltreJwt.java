package tn.iit.stages.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.filter.OncePerRequestFilter;

/** Lit l'en-tête « Authorization: Bearer ... » et identifie l'utilisateur de la requête. */
public class FiltreJwt extends OncePerRequestFilter {

    private static final String PREFIXE = "Bearer ";

    private final JwtService jwt;
    private final UserDetailsService utilisateurs;

    public FiltreJwt(JwtService jwt, UserDetailsService utilisateurs) {
        this.jwt = jwt;
        this.utilisateurs = utilisateurs;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chaine) throws ServletException, IOException {
        String entete = request.getHeader("Authorization");
        if (entete != null && entete.startsWith(PREFIXE)) {
            try {
                String email = jwt.lireEmail(entete.substring(PREFIXE.length()));
                UserDetails utilisateur = utilisateurs.loadUserByUsername(email);
                SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                        utilisateur, null, utilisateur.getAuthorities()));
            } catch (JwtException | IllegalArgumentException | UsernameNotFoundException e) {
                // Jeton refusé : la requête continue sans utilisateur et recevra une réponse 401
                SecurityContextHolder.clearContext();
            }
        }
        chaine.doFilter(request, response);
    }
}
