package tn.iit.stages.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Création et vérification des jetons JWT. */
@Service
public class JwtService {

    private final SecretKey cle;
    private final long dureeMillis;

    @Autowired
    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.duree-minutes}") long dureeMinutes) {
        this.cle = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.dureeMillis = dureeMinutes * 60_000;
    }

    public String creer(String email) {
        Date maintenant = new Date();
        return Jwts.builder()
                .subject(email)
                .issuedAt(maintenant)
                .expiration(new Date(maintenant.getTime() + dureeMillis))
                .signWith(cle)
                .compact();
    }

    /** Renvoie l'e-mail du jeton. Lève une JwtException si la signature ou la date n'est pas valide. */
    public String lireEmail(String jeton) {
        return Jwts.parser().verifyWith(cle).build()
                .parseSignedClaims(jeton)
                .getPayload()
                .getSubject();
    }
}
