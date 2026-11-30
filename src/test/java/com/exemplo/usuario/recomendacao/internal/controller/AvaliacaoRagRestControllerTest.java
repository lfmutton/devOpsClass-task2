package com.exemplo.usuario.recomendacao.internal.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.exemplo.usuario.recomendacao.internal.client.JobAvaliacao;
import com.exemplo.usuario.recomendacao.internal.dto.AvaliacaoRequestDTO;
import com.exemplo.usuario.recomendacao.internal.dto.RagTraceDTO;
import com.exemplo.usuario.recomendacao.internal.service.AvaliacaoRagService;
import com.exemplo.usuario.recomendacao.internal.service.RagIndisponivelException;
import com.exemplo.usuario.shared.RecursoNaoEncontradoException;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class AvaliacaoRagRestControllerTest {

    @Mock
    private AvaliacaoRagService avaliacao;

    private AvaliacaoRagRestController controller;

    private final JobAvaliacao rodando =
            new JobAvaliacao("job-1", "running", 7L, null, null, null, null, null, null);

    @BeforeEach
    void setUp() {
        controller = new AvaliacaoRagRestController(avaliacao);
    }

    @Test
    void listaOsTraces() {
        var trace = new RagTraceDTO(7L, "pergunta", List.of("contexto"), "resposta", Instant.now());
        when(avaliacao.listarTraces()).thenReturn(List.of(trace));

        assertThat(controller.listarTraces()).containsExactly(trace);
    }

    @Test
    void avaliaComReferencia() {
        when(avaliacao.avaliar(7L, "SQL Basico")).thenReturn(rodando);

        assertThat(controller.avaliar(7L, new AvaliacaoRequestDTO("SQL Basico"))).isEqualTo(rodando);
    }

    @Test
    void avaliaSemCorpo() {
        when(avaliacao.avaliar(7L, null)).thenReturn(rodando);

        assertThat(controller.avaliar(7L, null)).isEqualTo(rodando);
    }

    @Test
    void consultaOResultadoEALista() {
        when(avaliacao.resultado("job-1")).thenReturn(rodando);
        when(avaliacao.listarAvaliacoes()).thenReturn(List.of(rodando));

        assertThat(controller.resultado("job-1")).isEqualTo(rodando);
        assertThat(controller.listarAvaliacoes()).containsExactly(rodando);
    }

    @Test
    void naoEncontradoVira404() {
        var resposta = controller.naoEncontrado(new RecursoNaoEncontradoException("Trace nao encontrado"));

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(resposta.getBody()).containsEntry("erro", "Trace nao encontrado");
    }

    @Test
    void servicoForaDoArVira503() {
        var resposta = controller.indisponivel(
                new RagIndisponivelException("Servico de avaliacao indisponivel", new RuntimeException()));

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }
}
