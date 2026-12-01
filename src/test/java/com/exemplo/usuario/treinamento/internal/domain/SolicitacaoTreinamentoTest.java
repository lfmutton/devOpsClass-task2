package com.exemplo.usuario.treinamento.internal.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;

import org.junit.jupiter.api.Test;

class SolicitacaoTreinamentoTest {

    private final Instant agora = Instant.parse("2026-11-30T12:00:00Z");

    private SolicitacaoTreinamento nova() {
        return new SolicitacaoTreinamento("  datasets/avaliacoes.csv ", agora);
    }

    @Test
    void comecaPendenteESemEspacosNoDataset() {
        SolicitacaoTreinamento s = nova();

        assertThat(s.getStatus()).isEqualTo(StatusTreinamento.PENDENTE);
        assertThat(s.getDatasetRef()).isEqualTo("datasets/avaliacoes.csv");
    }

    @Test
    void datasetEObrigatorio() {
        assertThatThrownBy(() -> new SolicitacaoTreinamento(" ", agora))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void segueOFluxoNormalAteConcluido() {
        SolicitacaoTreinamento s = nova();

        assertThat(s.atualizar(StatusTreinamento.EM_EXECUCAO, null, null, agora)).isTrue();
        assertThat(s.atualizar(StatusTreinamento.CONCLUIDO, "v2", null, agora)).isTrue();

        assertThat(s.getStatus()).isEqualTo(StatusTreinamento.CONCLUIDO);
        assertThat(s.getModeloVersao()).isEqualTo("v2");
    }

    @Test
    void podePularDePendenteDiretoProFinal() {
        SolicitacaoTreinamento s = nova();

        assertThat(s.atualizar(StatusTreinamento.FALHOU, null, "dataset nao encontrado", agora)).isTrue();

        assertThat(s.getStatus()).isEqualTo(StatusTreinamento.FALHOU);
        assertThat(s.getErro()).isEqualTo("dataset nao encontrado");
    }

    @Test
    void naoVoltaParaEmExecucaoDepoisDeConcluido() {
        SolicitacaoTreinamento s = nova();
        s.atualizar(StatusTreinamento.CONCLUIDO, "v2", null, agora);

        assertThat(s.atualizar(StatusTreinamento.EM_EXECUCAO, null, null, agora)).isFalse();
        assertThat(s.atualizar(StatusTreinamento.FALHOU, null, "x", agora)).isFalse();

        assertThat(s.getStatus()).isEqualTo(StatusTreinamento.CONCLUIDO);
    }
}
