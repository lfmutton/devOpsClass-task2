package com.exemplo.usuario.recomendacao.internal.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

class ContextoRagTest {

    private final Document curso = new Document("Curso: SQL", Map.of("cursoId", 1));
    private final Document ementaSql = new Document("Ementa SQL", Map.of("cursoId", 1));
    private final Document trilhaDocker = new Document("Trilha Docker", Map.of("cursoId", 4));

    private final ContextoRag contexto = new ContextoRag(List.of(curso), List.of(ementaSql, trilhaDocker));

    @Test
    void todosJuntaCursosEDocumentosNaOrdem() {
        assertThat(contexto.todos()).containsExactly(curso, ementaSql, trilhaDocker);
    }

    @Test
    void documentosDoCursoComparaPeloValorMesmoComIntegerNoBanco() {
        assertThat(contexto.documentosDoCurso(1L)).containsExactly(ementaSql);
        assertThat(contexto.documentosDoCurso(9L)).isEmpty();
    }

    @Test
    void cursoIdNuloQuandoODocumentoNaoTemCurso() {
        assertThat(ContextoRag.cursoId(new Document("Politica", Map.of("origem", "DOCUMENTO")))).isNull();
        assertThat(ContextoRag.cursoId(curso)).isEqualTo(1L);
    }

    @Test
    void soCursosNaoTemDocumentos() {
        assertThat(ContextoRag.soCursos(List.of(curso)).documentos()).isEmpty();
    }
}
