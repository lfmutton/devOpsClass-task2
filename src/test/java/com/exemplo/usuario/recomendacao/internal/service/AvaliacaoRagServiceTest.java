package com.exemplo.usuario.recomendacao.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.exemplo.usuario.recomendacao.internal.client.AvaliacaoRagClient;
import com.exemplo.usuario.recomendacao.internal.client.JobAvaliacao;
import com.exemplo.usuario.recomendacao.internal.client.PedidoAvaliacao;
import com.exemplo.usuario.recomendacao.internal.domain.RagTrace;
import com.exemplo.usuario.recomendacao.internal.dto.RagTraceDTO;
import com.exemplo.usuario.recomendacao.internal.repository.RagTraceRepository;
import com.exemplo.usuario.shared.RecursoNaoEncontradoException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AvaliacaoRagServiceTest {

    @Mock
    private RagTraceRepository traces;

    @Mock
    private AvaliacaoRagClient client;

    private AvaliacaoRagService service;

    private final JobAvaliacao rodando =
            new JobAvaliacao("job-1", "running", null, null, null, null, null, null, null);

    @BeforeEach
    void setUp() {
        service = new AvaliacaoRagService(traces, client);
    }

    // o id e gerado pelo banco; no teste unitario colocamos na mao
    private RagTrace trace(Long id) {
        RagTrace trace = new RagTrace("Nivel: INICIANTE. Competencias: sql",
                List.of("Curso: SQL Basico"), "Curso: SQL Basico. Motivo: base de sql");
        ReflectionTestUtils.setField(trace, "id", id);
        return trace;
    }

    @Test
    void avaliarMandaOTraceDoBanco() {
        when(traces.findById(7L)).thenReturn(Optional.of(trace(7L)));
        PedidoAvaliacao esperado = new PedidoAvaliacao(7L, "Nivel: INICIANTE. Competencias: sql",
                "Curso: SQL Basico. Motivo: base de sql", List.of("Curso: SQL Basico"), "");
        when(client.avaliar(esperado)).thenReturn(rodando);

        assertThat(service.avaliar(7L, null)).isEqualTo(rodando);
    }

    @Test
    void avaliarMandaAReferenciaSemEspacosNasPontas() {
        when(traces.findById(7L)).thenReturn(Optional.of(trace(7L)));

        service.avaliar(7L, "  SQL Basico  ");

        verify(client).avaliar(new PedidoAvaliacao(7L, "Nivel: INICIANTE. Competencias: sql",
                "Curso: SQL Basico. Motivo: base de sql", List.of("Curso: SQL Basico"), "SQL Basico"));
    }

    @Test
    void traceInexistenteNaoChamaOServico() {
        when(traces.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.avaliar(99L, null))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessage("Trace nao encontrado");
        verifyNoInteractions(client);
    }

    @Test
    void listarTracesConverteParaDTO() {
        when(traces.findTop20ByOrderByIdDesc()).thenReturn(List.of(trace(2L), trace(1L)));

        List<RagTraceDTO> lista = service.listarTraces();

        assertThat(lista).extracting(RagTraceDTO::id).containsExactly(2L, 1L);
        assertThat(lista.get(0).contextos()).containsExactly("Curso: SQL Basico");
    }

    @Test
    void resultadoEListaVemDoServicoDeAvaliacao() {
        when(client.buscar("job-1")).thenReturn(rodando);
        when(client.listar()).thenReturn(List.of(rodando));

        assertThat(service.resultado("job-1")).isEqualTo(rodando);
        assertThat(service.listarAvaliacoes()).containsExactly(rodando);
    }
}
