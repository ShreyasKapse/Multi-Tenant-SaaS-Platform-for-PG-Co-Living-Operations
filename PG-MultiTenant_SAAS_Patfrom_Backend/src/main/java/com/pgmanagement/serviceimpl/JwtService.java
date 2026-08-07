package com.pgmanagement.serviceimpl;

import java.security.Key;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import java.util.function.Function;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
//import org.springframework.stereotype.Service;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;


@Service
public class JwtService {

	
	
	 @Value("${jwt.secret}")
	    private String secretKey;

	    @Value("${jwt.expiration}")
	    private long jwtExpiration;

	    public String extractEmail(String token) {

	        return extractClaim(token, Claims::getSubject);

	    }

	    public String extractTokenId(String token) {

	        return extractClaim(token, Claims::getId);

	    }

	    public Instant extractExpirationInstant(String token) {

	        return extractExpiration(token).toInstant();

	    }

	    public <T> T extractClaim(String token,
	                              Function<Claims, T> claimsResolver) {

	        Claims claims = extractAllClaims(token);

	        return claimsResolver.apply(claims);

	    }

	    public String generateToken(String email) {

	        return Jwts.builder()
	                .id(UUID.randomUUID().toString())
	                .subject(email)
	                .issuedAt(new Date())
	                .expiration(new Date(System.currentTimeMillis() + jwtExpiration))
	                .signWith(getSignInKey())
	                .compact();

	    }

	    public boolean isTokenValid(String token, String email) {

	        String extractedEmail = extractEmail(token);

	        return extractedEmail.equals(email) && !isTokenExpired(token);

	    }

	    private boolean isTokenExpired(String token) {

	        return extractExpiration(token).before(new Date());

	    }

	    private Date extractExpiration(String token) {

	        return extractClaim(token, Claims::getExpiration);

	    }

	    private Claims extractAllClaims(String token) {

	        return Jwts.parser().verifyWith((SecretKey) getSignInKey()).build().parseSignedClaims(token).getPayload();

	    }

	    private Key getSignInKey() {

	        return Keys.hmacShaKeyFor(secretKey.getBytes());

	    }

}
