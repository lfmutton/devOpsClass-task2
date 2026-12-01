package com.exemplo.usuario.agente.internal.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Set;

import org.junit.jupiter.api.Test;

class ConsentimentoTest {

    private final Instant agora = Instant.parse("2026-12-01T10:00:00Z");

    private Consentimento consentimento() {
        return new Consentimento(42L, Set.of(EscopoFerramenta.LEMBRETES_ESCREVER), agora, agora.plus(30, ChronoUnit.DAYS));
    }

    @Test
    void permiteOEscopoConsentidoDentroDaValidade() {
        assertThat(consentimento().recusa(42L, EscopoFerramenta.LEMBRETES_ESCREVER, agora)).isEmpty();
    }

    @Test
    void recusaEscopoNaoConsentido() {
        assertThat(consentimento().recusa(42L, EscopoFerramenta.PERFIL_LER, agora))
                .contains("consentimento nao cobre ferramentas:perfil:ler");
    }

    @Test
    void recusaOutroColaborador() {
        assertThat(consentimento().recusa(7L, EscopoFerramenta.LEMBRETES_ESCREVER, agora))
                .contains("consentimento de outro colaborador");
    }

    @Test
    void recusaDepoisDeRevogado() {
        Consentimento c = consentimento();
        c.revogar(agora.plusSeconds(60));

        assertThat(c.recusa(42L, EscopoFerramenta.LEMBRETES_ESCREVER, agora.plusSeconds(61)))
                .contains("consentimento revogado");
        assertThat(c.ativo(agora.plusSeconds(61))).isFalse();
    }

    @Test
    void recusaDepoisDeExpirar() {
        assertThat(consentimento().recusa(42L, EscopoFerramenta.LEMBRETES_ESCREVER, agora.plus(31, ChronoUnit.DAYS)))
                .contains("consentimento expirado");
    }

    @Test
    void precisaDeEscopoEValidadeNoFuturo() {
        assertThatThrownBy(() -> new Consentimento(42L, Set.of(), agora, agora.plusSeconds(10)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Consentimento(42L, Set.of(EscopoFerramenta.PERFIL_LER), agora, agora))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void escopoDesconhecidoERecusado() {
        assertThatThrownBy(() -> EscopoFerramenta.de("ferramentas:tudo"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
