package com.exemplo.usuario.treinamento.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import com.exemplo.usuario.shared.RecursoNaoEncontradoException;
import com.exemplo.usuario.treinamento.internal.domain.MensagemRecebida;
import com.exemplo.usuario.treinamento.internal.domain.SolicitacaoTreinamento;
import com.exemplo.usuario.treinamento.internal.domain.StatusTreinamento;
import com.exemplo.usuario.treinamento.internal.mensageria.TreinamentoStatusMensagem;
import com.exemplo.usuario.treinamento.internal.repository.MensagemRecebidaRepository;
import com.exemplo.usuario.treinamento.internal.repository.SolicitacaoTreinamentoRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AtualizacaoStatusServiceTest {

    @Mock
    private SolicitacaoTreinamentoRepository solicitacoes;

    @Mock
    private MensagemRecebidaRepository recebidas;

    private AtualizacaoStatusService service;

    private final SolicitacaoTreinamento solicitacao =
            new SolicitacaoTreinamento("datasets/avaliacoes.csv", Instant.now());

    @BeforeEach
    void setUp() {
        service = new AtualizacaoStatusService(solicitacoes, recebidas);
    }

    private TreinamentoStatusMensagem msg(String status, String versao) {
        return new TreinamentoStatusMensagem(UUID.randomUUID(), 10L, status, versao, null);
    }

    @Test
    void atualizaASolicitacaoEGuardaOIdDaMensagem() {
        when(solicitacoes.findById(10L)).thenReturn(Optional.of(solicitacao));

        service.aplicar(msg("CONCLUIDO", "v3"));

        assertThat(solicitacao.getStatus()).isEqualTo(StatusTreinamento.CONCLUIDO);
        assertThat(solicitacao.getModeloVersao()).isEqualTo("v3");
        verify(recebidas).save(any(MensagemRecebida.class));
    }

    @Test
    void mensagemRepetidaEIgnorada() {
        TreinamentoStatusMensagem repetida = msg("CONCLUIDO", "v3");
        when(recebidas.existsById(repetida.id().toString())).thenReturn(true);

        service.aplicar(repetida);

        verifyNoInteractions(solicitacoes);
        verify(recebidas, never()).save(any());
    }

    @Test
    void solicitacaoQueNaoExisteVaiProErro() {
        when(solicitacoes.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.aplicar(msg("EM_EXECUCAO", null)))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void statusDesconhecidoOuPendenteSaoRecusados() {
        assertThatThrownBy(() -> service.aplicar(msg("TREINANDO", null)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.aplicar(msg("PENDENTE", null)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void faltandoCampoObrigatorioERecusada() {
        var semId = new TreinamentoStatusMensagem(null, 10L, "CONCLUIDO", "v3", null);

        assertThatThrownBy(() -> service.aplicar(semId)).isInstanceOf(IllegalArgumentException.class);
    }
}
