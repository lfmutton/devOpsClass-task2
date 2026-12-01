package com.exemplo.usuario.recomendacao.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.exemplo.usuario.recomendacao.internal.domain.AvaliacaoRag;
import com.exemplo.usuario.recomendacao.internal.domain.StatusAvaliacao;
import com.exemplo.usuario.recomendacao.internal.mensageria.AvaliacaoStatusMensagem;
import com.exemplo.usuario.recomendacao.internal.repository.AvaliacaoRagRepository;
import com.exemplo.usuario.shared.RecursoNaoEncontradoException;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AtualizacaoAvaliacaoServiceTest {

    @Mock
    private AvaliacaoRagRepository avaliacoes;

    private AtualizacaoAvaliacaoService service;

    private final UUID avaliacaoId = UUID.randomUUID();
    private AvaliacaoRag avaliacao;

    @BeforeEach
    void setUp() {
        service = new AtualizacaoAvaliacaoService(avaliacoes);
        avaliacao = new AvaliacaoRag(avaliacaoId, 7L, "", Instant.now());
    }

    private AvaliacaoStatusMensagem msg(String status, Map<String, Double> notas, String erro) {
        return new AvaliacaoStatusMensagem(UUID.randomUUID(), avaliacaoId, status, notas, erro);
    }

    private void existe() {
        when(avaliacoes.findById(avaliacaoId)).thenReturn(Optional.of(avaliacao));
    }

    @Test
    void concluidaGravaAsNotas() {
        existe();

        assertThat(service.aplicar(msg("CONCLUIDA", Map.of("faithfulness", 1.0, "answer_relevancy", 0.8), null)))
                .isTrue();

        assertThat(avaliacao.paraDTO().status()).isEqualTo(StatusAvaliacao.CONCLUIDA);
        assertThat(avaliacao.paraDTO().notas()).containsEntry("faithfulness", 1.0);
    }

    @Test
    void emExecucaoDepoisDeConcluidaEIgnorado() {
        existe();
        service.aplicar(msg("CONCLUIDA", Map.of("faithfulness", 1.0), null));

        assertThat(service.aplicar(msg("EM_EXECUCAO", null, null))).isFalse();

        assertThat(avaliacao.paraDTO().status()).isEqualTo(StatusAvaliacao.CONCLUIDA);
    }

    @Test
    void pendenteVindoDaFilaEIgnorado() {
        existe();

        service.aplicar(msg("PENDENTE", null, null));

        assertThat(avaliacao.paraDTO().status()).isEqualTo(StatusAvaliacao.PENDENTE);
    }

    @Test
    void erroGrandeECortadoEm1000Caracteres() {
        existe();

        service.aplicar(msg("FALHOU", null, "x".repeat(5000)));

        assertThat(avaliacao.paraDTO().erro()).hasSize(1000);
    }

    @Test
    void avaliacaoInexistenteVaiPraDlq() {
        when(avaliacoes.findById(avaliacaoId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.aplicar(msg("CONCLUIDA", Map.of(), null)))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void mensagemForaDoContratoVaiPraDlq() {
        assertThatThrownBy(() -> service.aplicar(new AvaliacaoStatusMensagem(null, avaliacaoId, "CONCLUIDA", null, null)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.aplicar(msg("INVENTADO", null, null)))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(avaliacoes);
    }
}
