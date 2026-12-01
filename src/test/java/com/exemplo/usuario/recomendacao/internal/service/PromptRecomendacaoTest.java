package com.exemplo.usuario.recomendacao.internal.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.exemplo.usuario.recomendacao.internal.dto.RecomendacaoRequestDTO;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

class PromptRecomendacaoTest {

    private final RecomendacaoRequestDTO pedido =
            new RecomendacaoRequestDTO(42L, "INICIANTE", List.of("java", "sql"));

    @Test
    void consultaTemNivelECompetencias() {
        assertThat(PromptRecomendacao.consulta(pedido))
                .isEqualTo("Nivel INICIANTE. Competencias: java, sql");
    }

    @Test
    void mensagemListaOsCursosComOId() {
        Document doc = new Document("Curso: SQL Avancado", Map.of("cursoId", 1, "titulo", "SQL Avancado"));

        assertThat(PromptRecomendacao.mensagem(pedido, List.of(doc)))
                .contains("cursoId=1")
                .contains("Curso: SQL Avancado");
    }

    @Test
    void regrasPrendemOMotivoAoConteudoDoCurso() {
        // RAGAS (faithfulness): o motivo nao pode afirmar o que nao esta no contexto.
        assertThat(PromptRecomendacao.REGRAS)
                .contains("cita so temas escritos")
                .contains("nao afirme nivel, publico, dificuldade ou beneficios");
    }

    @Test
    void naoMandaOColaboradorIdParaOGemini() {
        // RNF03: dado pessoal nao sai para o servico externo.
        assertThat(PromptRecomendacao.mensagem(pedido, List.of())).doesNotContain("42");
    }
}