package com.exemplo.usuario.recomendacao.internal.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.exemplo.usuario.recomendacao.internal.domain.RagTrace;
import com.exemplo.usuario.recomendacao.internal.dto.CursoRecomendadoDTO;
import com.exemplo.usuario.recomendacao.internal.dto.RecomendacaoRequestDTO;
import com.exemplo.usuario.recomendacao.internal.dto.RecomendacaoResponseDTO;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

class TraceRecomendacaoTest {

    private final RecomendacaoRequestDTO pedido =
            new RecomendacaoRequestDTO(42L, "INICIANTE", List.of("sql"));

    private final List<Document> recuperados = List.of(
            new Document("Curso: SQL Avancado", Map.of("cursoId", 1)),
            new Document("Curso: Docker na Pratica", Map.of("cursoId", 4)));

    private final RecomendacaoResponseDTO semCursos = new RecomendacaoResponseDTO(List.of());

    @Test
    void guardaTodosOsContextosRecuperados() {
        RagTrace trace = TraceRecomendacao.de(pedido, recuperados, semCursos);

        assertThat(trace.getContextos())
                .containsExactly("Curso: SQL Avancado", "Curso: Docker na Pratica");
    }

    @Test
    void naoGuardaOColaboradorId() {
        RagTrace trace = TraceRecomendacao.de(pedido, recuperados, semCursos);

        assertThat(trace.getPergunta()).contains("INICIANTE").contains("sql").doesNotContain("42");
    }

    @Test
    void respostaListaCadaCursoComMotivo() {
        var resposta = new RecomendacaoResponseDTO(List.of(
                new CursoRecomendadoDTO(1L, "SQL Avancado", "Base de SQL", List.of()),
                new CursoRecomendadoDTO(4L, "Docker na Pratica", "Containers", List.of())));

        assertThat(TraceRecomendacao.texto(resposta)).isEqualTo(
                "Curso: SQL Avancado. Motivo: Base de SQL\n"
                        + "Curso: Docker na Pratica. Motivo: Containers");
    }

    @Test
    void semRecomendacaoTemTextoPadrao() {
        assertThat(TraceRecomendacao.texto(semCursos)).isEqualTo(TraceRecomendacao.SEM_RECOMENDACAO);
    }
}