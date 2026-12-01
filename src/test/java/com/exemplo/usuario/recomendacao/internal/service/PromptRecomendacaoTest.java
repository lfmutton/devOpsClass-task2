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

        assertThat(PromptRecomendacao.mensagem(pedido, ContextoRag.soCursos(List.of(doc))))
                .contains("cursoId=1")
                .contains("Curso: SQL Avancado");
    }

    @Test
    void regrasPrendemOMotivoAoConteudoDoCurso() {
        // RAGAS (faithfulness): o motivo nao pode afirmar o que nao esta no contexto.
        assertThat(PromptRecomendacao.REGRAS)
                .contains("cita so o que esta escrito")
                .contains("nao afirme nivel, publico, dificuldade ou beneficios");
    }

    @Test
    void naoMandaOColaboradorIdParaOGemini() {
        // RNF03: dado pessoal nao sai para o servico externo.
        assertThat(PromptRecomendacao.mensagem(pedido, ContextoRag.soCursos(List.of()))).doesNotContain("42");
    }

    @Test
    void documentosDeApoioEntramNumaSecaoPropria() {
        Document curso = new Document("Curso: SQL Avancado", Map.of("cursoId", 1));
        Document ementa = new Document("Documento: Ementa SQL. Trecho: Pre-requisito: SELECT", Map.of("cursoId", 1));

        String texto = PromptRecomendacao.mensagem(pedido, new ContextoRag(List.of(curso), List.of(ementa)));

        assertThat(texto).contains("Documentos de apoio").contains("Pre-requisito: SELECT");
        assertThat(texto.indexOf("Cursos do contexto")).isLessThan(texto.indexOf("Documentos de apoio"));
    }

    @Test
    void semDocumentosNaoTemSecaoDeApoio() {
        Document curso = new Document("Curso: SQL Avancado", Map.of("cursoId", 1));

        assertThat(PromptRecomendacao.mensagem(pedido, ContextoRag.soCursos(List.of(curso))))
                .doesNotContain("Documentos de apoio");
    }

    @Test
    void regrasDizemQueDocumentoNaoERecomendado() {
        assertThat(PromptRecomendacao.REGRAS).contains("Documentos de apoio nunca sao recomendados");
    }

    @Test
    void regrasPedemParaUsarNivelEPreRequisitoDaEmenta() {
        // os documentos so valem a pena se o motivo aproveitar o que esta escrito neles
        assertThat(PromptRecomendacao.REGRAS).contains("cite esse nivel ou pre-requisito no motivo");
    }
}
