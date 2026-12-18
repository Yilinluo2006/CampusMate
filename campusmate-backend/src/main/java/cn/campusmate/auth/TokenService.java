package cn.campusmate.auth;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class TokenService {
    private static final String ISSUER = "campusmate";
    private final SecretKey key;

    public TokenService(@Value("${JWT_SECRET}") String secret) {
        key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
    }

    public String issue(long id) {
        Instant now = Instant.now();
        return Jwts.builder().issuer(ISSUER).subject(Long.toString(id))
                .issuedAt(Date.from(now)).expiration(Date.from(now.plusSeconds(7200)))
                .signWith(key).compact();
    }

    public long verify(String token) {
        var claims = Jwts.parser().verifyWith(key).requireIssuer(ISSUER).build()
                .parseSignedClaims(token).getPayload();
        if (claims.getExpiration() == null) {
            throw new IllegalArgumentException("missing expiration");
        }
        return Long.parseLong(claims.getSubject());
    }
}
