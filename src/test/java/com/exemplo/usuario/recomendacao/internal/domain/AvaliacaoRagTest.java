package com.exemplo.usuario.recomendacao.internal.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.exemplo.usuario.recomendacao.internal.dto.AvaliacaoRagDTO;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AvaliacaoRagTest {

    private final Instant agora = Instant.parse("2026-12-01T15:00:00Z");
    private final Instant depois = agora.plusSeconds(10);

    private AvaliacaoRag nova() {
        return new AvaliacaoRag(UUID.randomUUID(), 7L, "", agora);
    }

    @Test
    void nasceUmaAvaliacaoPendenteSemNotas() {
        AvaliacaoRagDTO dto = nova().paraDTO();

        assertThat(dto.status()).isEqualTo(StatusAvaliacao.PENDENTE);
        assertThat(dto.notas()).isNull();
        assertThat(dto.comReferencia()).isFalse();
    }

    @Test
    void concluidaGuardaAsNotas() {
        AvaliacaoRag avaliacao = nova();

        assertThat(avaliacao.atualizar(StatusAvaliacao.EM_EXECUCAO, null, null, agora)).isTrue();
        assertThat(avaliacao.atualizar(StatusAvaliacao.CONCLUIDA, Map.of("faithfulness", 1.0), null, depois)).isTrue();

        AvaliacaoRagDTO dto = avaliacao.paraDTO();
        assertThat(dto.status()).isEqualTo(StatusAvaliacao.CONCLUIDA);
        assertThat(dto.notas()).containsEntry("faithfulness", 1.0);
        assertThat(dto.erro()).isNull();
        assertThat(dto.atualizadaEm()).isEqualTo(depois);
    }

    @Test
    void falhouGuardaOErroENaoAsNotas() {
        AvaliacaoRag avaliacao = nova();

        avaliacao.atualizar(StatusAvaliacao.FALHOU, Map.of("faithfulness", 1.0), "TimeoutError", depois);

        assertThat(avaliacao.paraDTO().erro()).isEqualTo("TimeoutError");
        assertThat(avaliacao.paraDTO().notas()).isNull();
    }

    @Test
    void statusAtrasadoOuRepetidoEIgnorado() {
        // a fila pode entregar EM_EXECUCAO depois de CONCLUIDA, ou a mesma CONCLUIDA duas vezes
        AvaliacaoRag avaliacao = nova();
        avaliacao.atualizar(StatusAvaliacao.CONCLUIDA, Map.of("faithfulness", 0.5), null, depois);

        assertThat(avaliacao.atualizar(StatusAvaliacao.EM_EXECUCAO, null, null, depois)).isFalse();
        assertThat(avaliacao.atualizar(StatusAvaliacao.CONCLUIDA, Map.of("faithfulness", 0.9), null, depois)).isFalse();
        assertThat(avaliacao.atualizar(StatusAvaliacao.FALHOU, null, "x", depois)).isFalse();
        assertThat(avaliacao.paraDTO().notas()).containsEntry("faithfulness", 0.5);
    }

    @Test
    void comReferenciaQuandoOTextoNaoEVazio() {
        assertThat(new AvaliacaoRag(UUID.randomUUID(), 7L, "SQL Basico", agora).paraDTO().comReferencia()).isTrue();
    }
}
