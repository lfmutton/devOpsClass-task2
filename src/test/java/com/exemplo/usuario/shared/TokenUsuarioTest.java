package com.exemplo.usuario.shared;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtException;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TokenUsuarioTest {

    private static final String SEGREDO = "segredo-de-teste-com-mais-de-32-caracteres";

    @Test
    void tokenEmitidoEValidoNoMesmoSegredo() {
        TokenUsuario tokens = new TokenUsuario(SEGREDO, Duration.ofHours(8));
        Instant agora = Instant.now();

        TokenUsuario.Emitido emitido = tokens.emitir("7", "Ana", agora);

        var jwt = tokens.decoder().decode(emitido.token());
        assertThat(jwt.getSubject()).isEqualTo("7");
        assertThat(jwt.getClaimAsString("scope")).isEqualTo("colaborador");
        assertThat(emitido.expiraEm()).isEqualTo(agora.plus(Duration.ofHours(8)).truncatedTo(ChronoUnit.SECONDS));
        assertThat(jwt.getExpiresAt()).isEqualTo(emitido.expiraEm());
    }

    @Test
    void tokenDeOutroSegredoNaoVale() {
        TokenUsuario outro = new TokenUsuario("outro-segredo-tambem-com-mais-de-32-caracteres", Duration.ofHours(8));
        String token = outro.emitir("7", "Ana", Instant.now()).token();

        TokenUsuario tokens = new TokenUsuario(SEGREDO, Duration.ofHours(8));
        assertThatThrownBy(() -> tokens.decoder().decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenVencidoNaoVale() {
        TokenUsuario tokens = new TokenUsuario(SEGREDO, Duration.ofMinutes(5));
        String token = tokens.emitir("7", "Ana", Instant.now().minus(Duration.ofHours(1))).token();

        assertThatThrownBy(() -> tokens.decoder().decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void segredoCurtoGeraUmAleatorioESegueFuncionando() {
        TokenUsuario tokens = new TokenUsuario("", Duration.ofHours(8));

        String token = tokens.emitir("7", "Ana", Instant.now()).token();

        assertThat(tokens.decoder().decode(token).getSubject()).isEqualTo("7");
    }
}
