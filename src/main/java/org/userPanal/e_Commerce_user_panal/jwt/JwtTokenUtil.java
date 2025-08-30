package org.userPanal.e_Commerce_user_panal.jwt;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException; // Specific import

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import static javax.crypto.Cipher.SECRET_KEY;


@Component
public class JwtTokenUtil {

    // These values should be loaded from application.properties
    @Value("${application.security.jwt.secret-key}")
    private String secretKey; // This is your actual secret key string

    @Value("${application.security.jwt.expiration}")
    private long jwtExpiration; // In milliseconds

    // --- Token Generation ---
    public String generateToken(UserDetails userDetails) {
        Map<String, Object> claims = new HashMap<>();
        return buildToken(claims, userDetails, jwtExpiration);
    }

    public String generateToken(Map<String, Object> extraClaims, UserDetails userDetails) {
        return buildToken(extraClaims, userDetails, jwtExpiration);
    }

    private String buildToken(Map<String, Object> extraClaims, UserDetails userDetails, long expiration) {
        return Jwts.builder()
                .setClaims(extraClaims)
                .setSubject(userDetails.getUsername()) // userDetails.getUsername() should be the mobile number
                .setIssuedAt(new Date(System.currentTimeMillis()))
                .setExpiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(getSignInKey(), SignatureAlgorithm.HS256) // Ensure HS256 matches your config
                .compact();
    }

    // --- Token Extraction and Validation ---

    // Renamed for clarity: extractSubject is more generic than extractMobile
    // UserDetails.getUsername() is the subject of the token, which is your mobile number.
    public String extractSubject(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token); // This calls extractAllClaims
        return claimsResolver.apply(claims);
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey()) // Your secret key method
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
    private Key getSigningKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secretKey); // Your base64 encoded secret key
        return Keys.hmacShaKeyFor(keyBytes);
    }

    // Validate token against UserDetails
    public boolean isTokenValid(String token, UserDetails userDetails) {
        final String subject = extractSubject(token); // This is the mobile number
        return (subject.equals(userDetails.getUsername())) && !isTokenExpired(token);
    }

    // Helper to check if token is expired
    private boolean isTokenExpired(String token) {
        return extractClaim(token, Claims::getExpiration).before(new Date());
    }

    // Helper to get the signing key
    private Key getSignInKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secretKey); // Decode your base64 secret key
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String extractMobile(String token) {
        return extractClaim(token, Claims::getSubject);
    }

}
