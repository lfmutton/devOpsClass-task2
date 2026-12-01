package com.exemplo.usuario.shared;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

// JWT (HS256) da sessao de quem entra pela home (colaborador).
// Emitido no login (modulo colaborador) e conferido pela cadeia de seguranca de /api/** (SecurityConfig).
// Separado do token dos agentes (TokenAgente): segredo e emissor diferentes, um nao vale no lugar do outro.
@Component
public class TokenUsuario {

    static final String EMISSOR = "plataforma-core-usuarios";
    private static final Logger log = LoggerFactory.getLogger(TokenUsuario.class);

    private final NimbusJwtEncoder encoder;
    private final NimbusJwtDecoder decoder;
    private final Duration validade;

    public TokenUsuario(@Value("${plataforma.auth.token-secret:}") String segredo,
                        @Value("${plataforma.auth.token-validade:8h}") Duration validade) {
        SecretKey chave = chave(segredo);
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(chave));
        this.decoder = NimbusJwtDecoder.withSecretKey(chave).macAlgorithm(MacAlgorithm.HS256).build();
        this.decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(EMISSOR));
        this.validade = validade;
    }

    // sujeito = id do colaborador. O nome vai junto so para o front mostrar "Ola, Nome".
    public Emitido emitir(String sujeito, String nome, Instant agora) {
        // o exp do JWT e em segundos: devolve o mesmo valor que vai no token
        Instant expiraEm = agora.plus(validade).truncatedTo(ChronoUnit.SECONDS);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(EMISSOR)
                .subject(sujeito)
                .issuedAt(agora)
                .expiresAt(expiraEm)
                .claim("scope", "colaborador")
                .claim("nome", nome)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return new Emitido(encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue(), expiraEm);
    }

    // bean: a cadeia de /api/** (SecurityConfig) usa este decoder para conferir o Bearer.
    // A cadeia dos agentes (/ferramentas/**) passa o decoder dela explicitamente, entao nao e afetada.
    @Bean
    public JwtDecoder decoder() {
        return decoder;
    }

    private static SecretKey chave(String segredo) {
        byte[] bytes = segredo.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            // sem segredo (ou curto demais pro HS256): gera um aleatorio.
            // Funciona, mas quem estava logado precisa entrar de novo quando o core reinicia.
            log.warn("AUTH_TOKEN_SECRET vazio ou com menos de 32 caracteres; usando um segredo aleatorio");
            bytes = new byte[32];
            new SecureRandom().nextBytes(bytes);
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    public record Emitido(String token, Instant expiraEm) {
    }
}
