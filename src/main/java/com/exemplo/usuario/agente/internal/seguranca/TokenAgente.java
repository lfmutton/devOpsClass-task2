package com.exemplo.usuario.agente.internal.seguranca;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.stream.Collectors;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import com.exemplo.usuario.agente.internal.domain.EscopoFerramenta;
import com.exemplo.usuario.agente.internal.domain.TarefaAgente;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

// Token JWT (HS256) que o core gera pra cada tarefa de agente.
// Claims: sub, scope, colaborador_id, consentimento_id, tarefa_id, exp (core-ferramentas.yaml).
// Nao e bean JwtDecoder de proposito: so a cadeia /ferramentas/** usa (AgenteSecurityConfig),
// assim nao briga com o JWT dos usuarios que a pessoa 1 vai fazer.
@Component
public class TokenAgente {

    static final String EMISSOR = "plataforma-core";
    private static final Logger log = LoggerFactory.getLogger(TokenAgente.class);

    private final NimbusJwtEncoder encoder;
    private final NimbusJwtDecoder decoder;
    private final Duration validade;

    public TokenAgente(@Value("${plataforma.agente.token-secret:}") String segredo,
                       @Value("${plataforma.agente.token-validade:2h}") Duration validade) {
        SecretKey chave = chave(segredo);
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(chave));
        this.decoder = NimbusJwtDecoder.withSecretKey(chave).macAlgorithm(MacAlgorithm.HS256).build();
        this.decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(EMISSOR));
        this.validade = validade;
    }

    public String emitir(TarefaAgente tarefa, Set<EscopoFerramenta> escopos, Instant agora) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(EMISSOR)
                .subject("agente-tarefa-" + tarefa.getId())
                .issuedAt(agora)
                .expiresAt(agora.plus(validade))
                .claim("scope", escopos.stream().map(EscopoFerramenta::valor).collect(Collectors.joining(" ")))
                .claim("colaborador_id", tarefa.getColaboradorId())
                .claim("consentimento_id", tarefa.getConsentimentoId().toString())
                .claim("tarefa_id", tarefa.getId())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public JwtDecoder decoder() {
        return decoder;
    }

    private static SecretKey chave(String segredo) {
        byte[] bytes = segredo == null ? new byte[0] : segredo.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            // sem segredo (ou curto demais pro HS256): gera um aleatorio.
            // Funciona, mas os tokens deixam de valer quando o core reinicia.
            log.warn("AGENTE_TOKEN_SECRET vazio ou com menos de 32 caracteres; usando um segredo aleatorio");
            bytes = new byte[32];
            new SecureRandom().nextBytes(bytes);
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }
}
