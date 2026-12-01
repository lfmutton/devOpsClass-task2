package com.exemplo.usuario.recomendacao.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.exemplo.usuario.recomendacao.internal.domain.AvaliacaoRag;
import com.exemplo.usuario.recomendacao.internal.domain.RagTrace;
import com.exemplo.usuario.recomendacao.internal.domain.StatusAvaliacao;
import com.exemplo.usuario.recomendacao.internal.dto.AvaliacaoRagDTO;
import com.exemplo.usuario.recomendacao.internal.mensageria.AvaliacaoSolicitadaMensagem;
import com.exemplo.usuario.recomendacao.internal.mensageria.FilasAvaliacao;
import com.exemplo.usuario.recomendacao.internal.repository.AvaliacaoRagRepository;
import com.exemplo.usuario.recomendacao.internal.repository.RagTraceRepository;
import com.exemplo.usuario.shared.RecursoNaoEncontradoException;
import com.exemplo.usuario.shared.outbox.Outbox;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AvaliacaoRagServiceTest {

    @Mock
    private RagTraceRepository traces;

    @Mock
    private AvaliacaoRagRepository avaliacoes;

    @Mock
    private Outbox outbox;

    private AvaliacaoRagService service;

    private final RagTrace trace = new RagTrace("Nivel INICIANTE. Competencias: sql",
            List.of("Curso: SQL Basico. Conteudo: SELECT"), "Curso: SQL Basico. Motivo: cobre SELECT");

    @BeforeEach
    void setUp() {
        service = new AvaliacaoRagService(traces, avaliacoes, outbox);
        ReflectionTestUtils.setField(trace, "id", 7L);
    }

    private void salvarDevolveOMesmo() {
        when(avaliacoes.save(any(AvaliacaoRag.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void avaliarGravaPendenteEPublicaPeloOutboxNaFilaCerta() {
        when(traces.findById(7L)).thenReturn(Optional.of(trace));
        salvarDevolveOMesmo();

        AvaliacaoRagDTO dto = service.avaliar(7L, "  SQL Basico cobre sql  ");

        ArgumentCaptor<AvaliacaoSolicitadaMensagem> mensagem = ArgumentCaptor.forClass(AvaliacaoSolicitadaMensagem.class);
        ArgumentCaptor<UUID> idMensagem = ArgumentCaptor.forClass(UUID.class);
        verify(outbox).registrar(idMensagem.capture(), eq(FilasAvaliacao.SOLICITADA), mensagem.capture());
        AvaliacaoSolicitadaMensagem m = mensagem.getValue();
        assertThat(idMensagem.getValue()).isEqualTo(m.id());
        assertThat(m.avaliacaoId().toString()).isEqualTo(dto.id());
        assertThat(m.traceId()).isEqualTo(7L);
        assertThat(m.pergunta()).isEqualTo("Nivel INICIANTE. Competencias: sql");
        assertThat(m.contextos()).containsExactly("Curso: SQL Basico. Conteudo: SELECT");
        assertThat(m.referencia()).isEqualTo("SQL Basico cobre sql");
        assertThat(dto.status()).isEqualTo(StatusAvaliacao.PENDENTE);
        assertThat(dto.comReferencia()).isTrue();
    }

    @Test
    void semReferenciaMandaTextoVazio() {
        when(traces.findById(7L)).thenReturn(Optional.of(trace));
        salvarDevolveOMesmo();

        AvaliacaoRagDTO dto = service.avaliar(7L, null);

        ArgumentCaptor<AvaliacaoSolicitadaMensagem> mensagem = ArgumentCaptor.forClass(AvaliacaoSolicitadaMensagem.class);
        verify(outbox).registrar(any(), eq(FilasAvaliacao.SOLICITADA), mensagem.capture());
        assertThat(mensagem.getValue().referencia()).isEmpty();
        assertThat(dto.comReferencia()).isFalse();
    }

    @Test
    void traceInexistenteNaoGravaNemPublica() {
        when(traces.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.avaliar(99L, null)).isInstanceOf(RecursoNaoEncontradoException.class);
        verifyNoInteractions(avaliacoes, outbox);
    }

    @Test
    void resultadoLeDoBanco() {
        UUID id = UUID.randomUUID();
        when(avaliacoes.findById(id)).thenReturn(Optional.of(new AvaliacaoRag(id, 7L, "", Instant.now())));

        assertThat(service.resultado(id.toString()).id()).isEqualTo(id.toString());
    }

    @Test
    void idQueNaoEUuidViraNaoEncontrado() {
        assertThatThrownBy(() -> service.resultado("nao-e-uuid")).isInstanceOf(RecursoNaoEncontradoException.class);
        verifyNoInteractions(avaliacoes);
    }

    @Test
    void listaAsAvaliacoesMaisNovas() {
        when(avaliacoes.findTop50ByOrderBySolicitadaEmDesc())
                .thenReturn(List.of(new AvaliacaoRag(UUID.randomUUID(), 7L, "", Instant.now())));

        assertThat(service.listarAvaliacoes()).extracting(AvaliacaoRagDTO::traceId).containsExactly(7L);
    }
}
