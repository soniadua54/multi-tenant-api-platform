package com.soniadua.multitenant.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

/**
 * Local-only substitute for Auth0. Spring Boot's OAuth2 resource-server
 * auto-configuration only wires a JwtDecoder automatically when
 * issuer-uri/jwk-set-uri is set (see application.yml) — leaving that unset
 * in the "local" profile and providing this bean instead means no HTTPS
 * call to a real identity provider is ever made while running locally.
 * Tokens signed with this shared secret can be minted with any JWT library
 * (or jwt.io) for testing — see README "Testing locally without Auth0."
 */
@Configuration
@Profile("local")
public class LocalJwtConfig {

    @Bean
    public JwtDecoder jwtDecoder(@Value("${platform.local-jwt-secret}") String secret) {
        SecretKeySpec key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        return NimbusJwtDecoder.withSecretKey(key).build();
    }
}
