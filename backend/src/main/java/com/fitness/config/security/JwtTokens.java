package com.fitness.config.security;

import com.fitness.entity.SysUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.HexFormat;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** 签发并验证 JWT，改密后使此前签发的令牌失效。 */
@Component
public class JwtTokens {
    private static final String ISSUER = "fitness-center";
    private static final String CREDENTIAL_VERSION = "credentialVersion";

    private final SecretKey key;
    private final JwtParser parser;
    private final Duration lifetime;
    private final Clock clock;

    public JwtTokens(@Value("${fitness.jwt.secret}") String secret,
                     @Value("${fitness.jwt.lifetime}") Duration lifetime, Clock clock) {
        this.key = secret.isBlank() ? Jwts.SIG.HS256.key().build()
                : Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        if (lifetime.isZero() || lifetime.isNegative()) {
            throw new IllegalArgumentException("JWT 有效期必须为正数");
        }
        this.lifetime = lifetime;
        this.clock = clock;
        this.parser = Jwts.parser().requireIssuer(ISSUER).verifyWith(key)
                .clock(() -> Date.from(clock.instant())).build();
    }

    public String issue(SysUser user) {
        Instant now = clock.instant();
        return Jwts.builder().issuer(ISSUER).subject(user.getId().toString())
                .claim("role", user.getRole().name())
                .claim(CREDENTIAL_VERSION, credentialVersion(user))
                .issuedAt(Date.from(now)).expiration(Date.from(now.plus(lifetime)))
                .signWith(key).compact();
    }

    public Claims parse(String token) {
        Claims claims = parser.parseSignedClaims(token).getPayload();
        if (claims.getExpiration() == null || claims.getSubject() == null) {
            throw new JwtException("令牌缺少必需声明");
        }
        return claims;
    }

    public boolean matchesAccount(Claims claims, SysUser user) {
        return user.getRole().name().equals(claims.get("role", String.class))
                && credentialVersion(user).equals(claims.get(CREDENTIAL_VERSION, String.class));
    }

    private String credentialVersion(SysUser user) {
        try {
            byte[] hash = user.getPasswordHash().getBytes(StandardCharsets.UTF_8);
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(hash));
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException("JDK 缺少 SHA-256", error);
        }
    }
}
