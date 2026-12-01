package com.exemplo.usuario.agente.internal.seguranca;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

// Cadeia so de /ferramentas/** (vem antes da cadeia geral do shared, que usa HTTP Basic).
// Aqui basta um token valido (assinatura, emissor e exp); escopo e consentimento sao
// conferidos em AutorizacaoFerramentas, pra negacao tambem ir pra auditoria.
@Configuration
public class AgenteSecurityConfig {

    @Bean
    @Order(1)
    SecurityFilterChain ferramentasAgenteFilterChain(HttpSecurity http, TokenAgente tokens) throws Exception {
        http
            .securityMatcher("/ferramentas/**")
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
            .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.decoder(tokens.decoder())));
        return http.build();
    }
}
