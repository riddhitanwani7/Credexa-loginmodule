package com.example.loginmod_credexa.util;



import com.example.loginmod_credexa.model.User;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * JWT Token Utility for creating, validating, and extracting information from JWT tokens
 * Handles both access and refresh tokens with different expiration times
 */
@Component
public class JwtUtil {

    private static final Logger logger = LoggerFactory.getLogger(JwtUtil.class);

    private final SecretKey secretKey;
    private final long jwtExpiration;
    private final long refreshExpiration;

    // JWT Claims
    public static final String CLAIM_USER_ID = "userId";
    public static final String CLAIM_USERNAME = "username";
    public static final String CLAIM_EMAIL = "email";
    public static final String CLAIM_ROLE = "role";
    public static final String CLAIM_AUTHORITIES = "authorities";
    public static final String CLAIM_FULL_NAME = "fullName";
    public static final String CLAIM_TOKEN_TYPE = "tokenType";
    public static final String CLAIM_SESSION_ID = "sessionId";

    // Token Types
    public static final String TOKEN_TYPE_ACCESS = "access";
    public static final String TOKEN_TYPE_REFRESH = "refresh";

    public JwtUtil(@Value("${jwt.secret}") String secret,
                   @Value("${jwt.expiration}") long jwtExpiration,
                   @Value("${jwt.refresh-expiration}") long refreshExpiration) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes());
        this.jwtExpiration = jwtExpiration;
        this.refreshExpiration = refreshExpiration;
    }

    /**
     * Generate access token for user
     */
    public String generateAccessToken(User user, String sessionId) {
        Map<String, Object> claims = createUserClaims(user, sessionId);
        claims.put(CLAIM_TOKEN_TYPE, TOKEN_TYPE_ACCESS);
        
        return createToken(claims, user.getUsername(), jwtExpiration);
    }

    /**
     * Generate refresh token for user
     */
    public String generateRefreshToken(User user, String sessionId) {
        Map<String, Object> claims = new HashMap<>();
        claims.put(CLAIM_USER_ID, user.getId());
        claims.put(CLAIM_USERNAME, user.getUsername());
        claims.put(CLAIM_TOKEN_TYPE, TOKEN_TYPE_REFRESH);
        claims.put(CLAIM_SESSION_ID, sessionId);
        
        return createToken(claims, user.getUsername(), refreshExpiration);
    }

    /**
     * Generate token from authentication
     */
    public String generateTokenFromAuthentication(Authentication authentication, String sessionId) {
        String username = authentication.getName();
        String authorities = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.joining(","));

        Map<String, Object> claims = new HashMap<>();
        claims.put(CLAIM_USERNAME, username);
        claims.put(CLAIM_AUTHORITIES, authorities);
        claims.put(CLAIM_TOKEN_TYPE, TOKEN_TYPE_ACCESS);
        claims.put(CLAIM_SESSION_ID, sessionId);

        return createToken(claims, username, jwtExpiration);
    }

    /**
     * Create JWT token with claims and expiration
     */
    private String createToken(Map<String, Object> claims, String subject, long expiration) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expiration);

        return Jwts.builder()
                .setClaims(claims)
                .setSubject(subject)
                .setIssuedAt(now)
                .setExpiration(expiryDate)
                .setIssuer("banking-auth-service")
                .signWith(secretKey, SignatureAlgorithm.HS512)
                .compact();
    }

    /**
     * Create user claims for JWT token
     */
    private Map<String, Object> createUserClaims(User user, String sessionId) {
        Map<String, Object> claims = new HashMap<>();
        claims.put(CLAIM_USER_ID, user.getId());
        claims.put(CLAIM_USERNAME, user.getUsername());
        claims.put(CLAIM_EMAIL, user.getEmail());
        claims.put(CLAIM_ROLE, user.getRole().name());
        claims.put(CLAIM_FULL_NAME, user.getFullName());
        claims.put(CLAIM_SESSION_ID, sessionId);
        return claims;
    }

    /**
     * Extract username from token
     */
    public String getUsernameFromToken(String token) {
        return getClaimFromToken(token, Claims::getSubject);
    }

    /**
     * Extract user ID from token
     */
    public Long getUserIdFromToken(String token) {
        return getClaimFromToken(token, claims -> claims.get(CLAIM_USER_ID, Long.class));
    }

    /**
     * Extract user role from token
     */
    public String getRoleFromToken(String token) {
        return getClaimFromToken(token, claims -> claims.get(CLAIM_ROLE, String.class));
    }

    /**
     * Extract session ID from token
     */
    public String getSessionIdFromToken(String token) {
        return getClaimFromToken(token, claims -> claims.get(CLAIM_SESSION_ID, String.class));
    }

    /**
     * Extract token type from token
     */
    public String getTokenTypeFromToken(String token) {
        return getClaimFromToken(token, claims -> claims.get(CLAIM_TOKEN_TYPE, String.class));
    }

    /**
     * Extract expiration date from token
     */
    public Date getExpirationDateFromToken(String token) {
        return getClaimFromToken(token, Claims::getExpiration);
    }

    /**
     * Extract issued at date from token
     */
    public Date getIssuedAtDateFromToken(String token) {
        return getClaimFromToken(token, Claims::getIssuedAt);
    }

    /**
     * Extract all claims from token
     */
    public Claims getAllClaimsFromToken(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(secretKey)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    /**
     * Extract specific claim from token
     */
    public <T> T getClaimFromToken(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = getAllClaimsFromToken(token);
        return claimsResolver.apply(claims);
    }

    /**
     * Check if token is expired
     */
    public Boolean isTokenExpired(String token) {
        try {
            final Date expiration = getExpirationDateFromToken(token);
            return expiration.before(new Date());
        } catch (Exception e) {
            logger.warn("Error checking token expiration: {}", e.getMessage());
            return true;
        }
    }

    /**
     * Check if token is valid (not expired and properly signed)
     */
    public Boolean isTokenValid(String token) {
        try {
            Jwts.parserBuilder()
                .setSigningKey(secretKey)
                .build()
                .parseClaimsJws(token);
            return !isTokenExpired(token);
        } catch (ExpiredJwtException e) {
            logger.debug("Token expired: {}", e.getMessage());
            return false;
        } catch (UnsupportedJwtException e) {
            logger.warn("Unsupported JWT token: {}", e.getMessage());
            return false;
        } catch (MalformedJwtException e) {
            logger.warn("Malformed JWT token: {}", e.getMessage());
            return false;
        } catch (SecurityException | IllegalArgumentException e) {
            logger.warn("Invalid JWT token: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Validate token against username
     */
    public Boolean validateToken(String token, String username) {
        final String tokenUsername = getUsernameFromToken(token);
        return (username.equals(tokenUsername) && isTokenValid(token));
    }

    /**
     * Check if token can be refreshed (not expired by more than refresh threshold)
     */
    public Boolean canTokenBeRefreshed(String token) {
        try {
            final Date expiration = getExpirationDateFromToken(token);
            // Allow refresh if token expired within the last hour
            final long refreshThreshold = 60 * 60 * 1000; // 1 hour in milliseconds
            return expiration.getTime() + refreshThreshold > System.currentTimeMillis();
        } catch (Exception e) {
            logger.debug("Cannot refresh token: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Get time remaining until token expires (in milliseconds)
     */
    public long getTimeUntilExpiration(String token) {
        try {
            final Date expiration = getExpirationDateFromToken(token);
            return Math.max(0, expiration.getTime() - System.currentTimeMillis());
        } catch (Exception e) {
            logger.debug("Error calculating time until expiration: {}", e.getMessage());
            return 0;
        }
    }

    /**
     * Get token expiration as LocalDateTime
     */
    public LocalDateTime getTokenExpirationAsLocalDateTime(String token) {
        Date expiration = getExpirationDateFromToken(token);
        return expiration.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
    }

    /**
     * Check if token is access token
     */
    public boolean isAccessToken(String token) {
        String tokenType = getTokenTypeFromToken(token);
        return TOKEN_TYPE_ACCESS.equals(tokenType);
    }

    /**
     * Check if token is refresh token
     */
    public boolean isRefreshToken(String token) {
        String tokenType = getTokenTypeFromToken(token);
        return TOKEN_TYPE_REFRESH.equals(tokenType);
    }

    /**
     * Generate token hash for storage (for session management)
     */
    public String generateTokenHash(String token) {
        return String.valueOf(token.hashCode());
    }

    /**
     * Extract authorities from token
     */
    public String getAuthoritiesFromToken(String token) {
        return getClaimFromToken(token, claims -> claims.get(CLAIM_AUTHORITIES, String.class));
    }

    /**
     * Check if token was issued after a specific date (useful for logout validation)
     */
    public boolean isTokenIssuedAfter(String token, LocalDateTime date) {
        Date issuedAt = getIssuedAtDateFromToken(token);
        Date checkDate = Date.from(date.atZone(ZoneId.systemDefault()).toInstant());
        return issuedAt.after(checkDate);
    }

    /**
     * Get JWT expiration time in milliseconds
     */
    public long getJwtExpiration() {
        return jwtExpiration;
    }

    /**
     * Get refresh token expiration time in milliseconds
     */
    public long getRefreshExpiration() {
        return refreshExpiration;
    }

    /**
     * Create a short-lived token for password reset or email verification
     */
    public String generateShortLivedToken(String username, String purpose, long expirationMinutes) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("purpose", purpose);
        claims.put(CLAIM_TOKEN_TYPE, "short_lived");
        
        return createToken(claims, username, expirationMinutes * 60 * 1000);
    }

    /**
     * Validate short-lived token
     */
    public boolean validateShortLivedToken(String token, String username, String expectedPurpose) {
        try {
            Claims claims = getAllClaimsFromToken(token);
            String tokenUsername = claims.getSubject();
            String purpose = claims.get("purpose", String.class);
            String tokenType = claims.get(CLAIM_TOKEN_TYPE, String.class);
            
            return username.equals(tokenUsername) && 
                   expectedPurpose.equals(purpose) && 
                   "short_lived".equals(tokenType) && 
                   isTokenValid(token);
        } catch (Exception e) {
            logger.debug("Short-lived token validation failed: {}", e.getMessage());
            return false;
        }
    }
}