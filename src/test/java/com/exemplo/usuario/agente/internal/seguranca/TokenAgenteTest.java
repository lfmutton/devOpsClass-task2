package com.exemplo.usuario.agente.internal.seguranca;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import com.exemplo.usuario.agente.internal.domain.EscopoFerramenta;
import com.exemplo.usuario.agente.internal.domain.TarefaAgente;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.test.util.ReflectionTestUtils;

class TokenAgenteTest {

    private static final String SEGREDO = "segredo-de-teste-com-mais-de-32-caracteres";

    private final UUID consentimento = UUID.randomUUID();

    private TarefaAgente tarefa() {
        TarefaAgente t = new TarefaAgente(42L, TarefaAgente.Tipo.ACOMPANHAMENTO, consentimento, Instant.now());
        ReflectionTestUtils.setField(t, "id", 12L);
        return t;
    }

    @Test
    void tokenEmitidoVoltaComAsClaimsDoContrato() {
        TokenAgente tokens = new TokenAgente(SEGREDO, Duration.ofHours(2));

        String token = tokens.emitir(tarefa(), Set.of(EscopoFerramenta.LEMBRETES_ESCREVER), Instant.now());
        Jwt jwt = tokens.decoder().decode(token);

        assertThat(jwt.getClaimAsString("iss")).isEqualTo("plataforma-core");
        assertThat(jwt.getSubject()).isEqualTo("agente-tarefa-12");
        assertThat(jwt.getClaimAsString("scope")).isEqualTo("ferramentas:lembretes:escrever");
        assertThat(((Number) jwt.getClaim("colaborador_id")).longValue()).isEqualTo(42L);
        assertThat(jwt.getClaimAsString("consentimento_id")).isEqualTo(consentimento.toString());
        assertThat(((Number) jwt.getClaim("tarefa_id")).longValue()).isEqualTo(12L);
    }

    @Test
    void tokenAssinadoComOutroSegredoNaoVale() {
        String token = new TokenAgente(SEGREDO, Duration.ofHours(2))
                .emitir(tarefa(), Set.of(EscopoFerramenta.LEMBRETES_ESCREVER), Instant.now());

        TokenAgente outro = new TokenAgente("outro-segredo-tambem-com-mais-de-32-caracteres", Duration.ofHours(2));

        assertThatThrownBy(() -> outro.decoder().decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenVencidoNaoVale() {
        TokenAgente tokens = new TokenAgente(SEGREDO, Duration.ofMinutes(1));
        String token = tokens.emitir(tarefa(), Set.of(EscopoFerramenta.LEMBRETES_ESCREVER),
                Instant.now().minus(Duration.ofHours(1)));

        assertThatThrownBy(() -> tokens.decoder().decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void semSegredoAindaFunciona() {
        TokenAgente tokens = new TokenAgente("", Duration.ofHours(2));

        String token = tokens.emitir(tarefa(), Set.of(EscopoFerramenta.PERFIL_LER), Instant.now());

        assertThat(tokens.decoder().decode(token).getSubject()).isEqualTo("agente-tarefa-12");
    }
}
