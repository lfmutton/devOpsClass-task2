package com.exemplo.usuario.recomendacao.internal.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.exemplo.usuario.recomendacao.internal.dto.CursoRecomendadoDTO;
import com.exemplo.usuario.recomendacao.internal.service.RespostaGemini.Sugestao;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

class ValidadorRecomendacaoTest {

    // O metadata vem do banco com cursoId como Integer, por isso usamos 1, 2, 3 (int).
    private static Document curso(int id, String titulo) {
        return new Document("Curso: " + titulo, Map.of("cursoId", id, "titulo", titulo));
    }

    private final List<Document> recuperados = List.of(
            curso(1, "SQL Avancado"), curso(2, "Spring Boot"), curso(3, "Git"), curso(4, "Docker"));

    @Test
    void aceitaCursoQueVeioDaBuscaComTituloEFonte() {
        List<CursoRecomendadoDTO> cursos = ValidadorRecomendacao.validar(
                List.of(new Sugestao(1L, "Precisa de SQL")), ContextoRag.soCursos(recuperados));

        assertThat(cursos).hasSize(1);
        assertThat(cursos.get(0).titulo()).isEqualTo("SQL Avancado");
        assertThat(cursos.get(0).motivo()).isEqualTo("Precisa de SQL");
        assertThat(cursos.get(0).fontes().get(0).trecho()).contains("SQL Avancado");
    }

    @Test
    void descartaCursoInventadoPeloGemini() {
        List<CursoRecomendadoDTO> cursos = ValidadorRecomendacao.validar(
                List.of(new Sugestao(99L, "curso que nao existe")), ContextoRag.soCursos(recuperados));

        assertThat(cursos).isEmpty();
    }

    @Test
    void removeRepetidosEMantemAOrdem() {
        List<CursoRecomendadoDTO> cursos = ValidadorRecomendacao.validar(List.of(
                new Sugestao(2L, "a"), new Sugestao(1L, "b"), new Sugestao(2L, "c")), ContextoRag.soCursos(recuperados));

        assertThat(cursos).extracting(CursoRecomendadoDTO::cursoId).containsExactly(2L, 1L);
    }

    @Test
    void limitaATresCursos() {
        List<CursoRecomendadoDTO> cursos = ValidadorRecomendacao.validar(List.of(
                        new Sugestao(1L, "a"), new Sugestao(2L, "b"), new Sugestao(3L, "c"), new Sugestao(4L, "d")),
                ContextoRag.soCursos(recuperados));

        assertThat(cursos).hasSize(3);
    }

    @Test
    void fontesTrazemOCursoESoOsDocumentosDele() {
        var ementaSql = new Document("Ementa SQL: pre-requisito SELECT", Map.of("cursoId", 1, "titulo", "Ementa SQL"));
        var trilhaGit = new Document("Trilha Git", Map.of("cursoId", 3, "titulo", "Trilha Git"));
        var contexto = new ContextoRag(recuperados, List.of(ementaSql, trilhaGit));

        List<CursoRecomendadoDTO> cursos = ValidadorRecomendacao.validar(
                List.of(new Sugestao(1L, "Precisa de SQL")), contexto);

        assertThat(cursos.get(0).fontes()).extracting("titulo").containsExactly("SQL Avancado", "Ementa SQL");
    }

    @Test
    void documentoNuncaViraRecomendacao() {
        // mesmo que o Gemini devolva o id de um documento, so cursos da busca passam
        var politica = new Document("Politica", Map.of("titulo", "Politica", "origem", "DOCUMENTO"));
        var contexto = new ContextoRag(recuperados, List.of(politica));

        assertThat(ValidadorRecomendacao.validar(List.of(new Sugestao(77L, "politica")), contexto)).isEmpty();
    }
}
