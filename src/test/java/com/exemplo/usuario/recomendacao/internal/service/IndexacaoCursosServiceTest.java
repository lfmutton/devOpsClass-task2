package com.exemplo.usuario.recomendacao.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.exemplo.usuario.curso.CursoService;
import com.exemplo.usuario.curso.dto.CursoResponseDTO;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;

@ExtendWith(MockitoExtension.class)
class IndexacaoCursosServiceTest {

    @Mock
    private CursoService cursos;

    @Mock
    private VectorStore vectorStore;

    @Captor
    private ArgumentCaptor<List<Document>> documentosGravados;

    @Test
    void deveIndexarCadaCursoComTextoEMetadados() {
        // DADO um curso cadastrado
        when(cursos.listarTodos()).thenReturn(List.of(
                new CursoResponseDTO(7L, "SQL Avancado", "JOINs e subconsultas")));

        // QUANDO indexamos
        int total = new IndexacaoCursosService(cursos, vectorStore).indexarTodos();

        // ENTAO o curso vai para o VectorStore com texto e metadados
        assertThat(total).isEqualTo(1);
        verify(vectorStore).add(documentosGravados.capture());
        Document doc = documentosGravados.getValue().get(0);
        assertThat(doc.getText()).contains("SQL Avancado").contains("JOINs e subconsultas");
        assertThat(doc.getMetadata())
                .containsEntry("cursoId", 7L)
                .containsEntry("titulo", "SQL Avancado")
                .containsEntry("origem", "CURSO");
    }

    @Test
    void mesmoCursoGeraSempreOMesmoId() {
        CursoResponseDTO curso = new CursoResponseDTO(7L, "SQL", "desc");
        assertThat(IndexacaoCursosService.paraDocumento(curso).getId())
                .isEqualTo(IndexacaoCursosService.paraDocumento(curso).getId());
    }

    @Test
    void cursoSemDescricaoAindaEIndexado() {
        Document doc = IndexacaoCursosService.paraDocumento(new CursoResponseDTO(8L, "Git", null));
        assertThat(doc.getText()).contains("Git");
    }

    @Test
    void semCursosNaoChamaOVectorStore() {
        when(cursos.listarTodos()).thenReturn(List.of());

        int total = new IndexacaoCursosService(cursos, vectorStore).indexarTodos();

        assertThat(total).isZero();
        verifyNoInteractions(vectorStore);
    }

    @Test
    void deveIndexarUmUnicoCurso() {
        CursoResponseDTO curso = new CursoResponseDTO(9L, "Docker", "Containers e imagens");

        new IndexacaoCursosService(cursos, vectorStore).indexar(curso);

        verify(vectorStore).add(documentosGravados.capture());
        assertThat(documentosGravados.getValue()).singleElement()
                .satisfies(doc -> assertThat(doc.getMetadata()).containsEntry("cursoId", 9L));
        verifyNoInteractions(cursos);
    }
}