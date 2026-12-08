package com.pos.system.config;

import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.core.*;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.*;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.*;
import java.util.Base64;
import java.util.UUID;

@Configuration
public class JwtConfig {
    private final KeyPair keyPair;
    public JwtConfig(@Value("${app.jwt.private-key-path:}") String privatePath, @Value("${app.jwt.public-key-path:}") String publicPath, @Value("${spring.profiles.active:dev}") String profile) {
        try { keyPair = privatePath.isBlank() || publicPath.isBlank() ? generate(profile) : load(privatePath, publicPath); }
        catch (Exception e) { throw new IllegalStateException("JWT signing keys are invalid", e); }
    }
    private KeyPair generate(String profile) throws GeneralSecurityException { if (profile.contains("prod")) throw new IllegalStateException("JWT signing key paths are required in production"); KeyPairGenerator g=KeyPairGenerator.getInstance("RSA"); g.initialize(2048); return g.generateKeyPair(); }
    private KeyPair load(String privatePath, String publicPath) throws Exception {
        byte[] priv=decodePem(Files.readString(Path.of(privatePath))); byte[] pub=decodePem(Files.readString(Path.of(publicPath)));
        return new KeyPair(KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(pub)), KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(priv)));
    }
    private byte[] decodePem(String pem) { return Base64.getDecoder().decode(pem.replaceAll("-----[^-]+-----", "").replaceAll("\\s", "")); }
    @Bean JwtEncoder jwtEncoder() { RSAKey key=new RSAKey.Builder((RSAPublicKey)keyPair.getPublic()).privateKey((RSAPrivateKey)keyPair.getPrivate()).keyID(UUID.randomUUID().toString()).build(); return new NimbusJwtEncoder(new ImmutableJWKSet<SecurityContext>(new JWKSet(key))); }
    @Bean JwtDecoder jwtDecoder(@Value("${app.jwt.issuer:http://localhost:8080}") String issuer, @Value("${app.jwt.audience:pos-api}") String audience) { NimbusJwtDecoder d= NimbusJwtDecoder.withPublicKey((RSAPublicKey)keyPair.getPublic()).signatureAlgorithm(org.springframework.security.oauth2.jose.jws.SignatureAlgorithm.RS256).build(); OAuth2TokenValidator<Jwt> audienceValidator=token -> token.getAudience().contains(audience)?OAuth2TokenValidatorResult.success():OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token","The required audience is missing",null)); d.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(issuer),audienceValidator)); return d; }
}
