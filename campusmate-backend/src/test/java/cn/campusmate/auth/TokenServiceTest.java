package cn.campusmate.auth;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Encoders;
import org.junit.jupiter.api.Test;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class TokenServiceTest {
    private final javax.crypto.SecretKey key = Jwts.SIG.HS256.key().build();
    private final TokenService tokens = new TokenService(Encoders.BASE64.encode(key.getEncoded()));

    @Test
    void carriesAccountId() {
        assertEquals(42L, tokens.verify(tokens.issue(42)));
    }

    @Test
    void rejectsAnotherSigningKey() {
        var other = new TokenService(Encoders.BASE64.encode(Jwts.SIG.HS256.key().build().getEncoded()));
        String token = other.issue(42);
        assertThrows(JwtException.class, () -> tokens.verify(token));
    }

    @Test
    void rejectsExpiredToken() {
        String token = Jwts.builder().issuer("campusmate").subject("42")
                .expiration(new Date(1000)).signWith(key).compact();
        assertThrows(ExpiredJwtException.class, () -> tokens.verify(token));
    }

    @Test
    void rejectsMissingExpiry() {
        String token = Jwts.builder().issuer("campusmate").subject("42").signWith(key).compact();
        assertThrows(IllegalArgumentException.class, () -> tokens.verify(token));
    }
}
