package com.exemplo.usuario.recomendacao.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

@ExtendWith(MockitoExtension.class)
class BuscaRagTest {

    @Mock
    private VectorStore vectorStore;

    private BuscaRag busca;

    // o metadata volta do banco com cursoId como Integer
    private final List<Document> cursos = List.of(
            new Document("Curso: SQL", Map.of("cursoId", 1, "titulo", "SQL")),
            new Document("Curso: Docker", Map.of("cursoId", 4, "titulo", "Docker")));

    @BeforeEach
    void setUp() {
        busca = new BuscaRag(vectorStore);
    }

    @Test
    void semCursosNaoFazASegundaBusca() {
        // economiza uma chamada de embedding ao Gemini
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of());

        ContextoRag contexto = busca.buscar("Nivel X. Competencias: culinaria");

        assertThat(contexto.cursos()).isEmpty();
        assertThat(contexto.documentos()).isEmpty();
        verify(vectorStore, times(1)).similaritySearch(any(SearchRequest.class));
    }

    @Test
    void segundaBuscaTrazSoDocumentosDosCursosEncontrados() {
        var ementa = new Document("Documento: Ementa SQL", Map.of("cursoId", 1, "origem", "DOCUMENTO"));
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(cursos, List.of(ementa));

        ContextoRag contexto = busca.buscar("Nivel X. Competencias: sql");

        ArgumentCaptor<SearchRequest> pedidos = ArgumentCaptor.forClass(SearchRequest.class);
        verify(vectorStore, times(2)).similaritySearch(pedidos.capture());
        SearchRequest deDocumentos = pedidos.getAllValues().get(1);
        assertThat(deDocumentos.getTopK()).isEqualTo(BuscaRag.TOP_K_DOCUMENTOS);
        assertThat(deDocumentos.getFilterExpression().toString()).contains("DOCUMENTO", "cursoId");
        assertThat(contexto.cursos()).hasSize(2);
        assertThat(contexto.documentos()).containsExactly(ementa);
    }

    @Test
    void filtroDosDocumentosUsaOsIdsDosCursos() {
        assertThat(BuscaRag.filtroDocumentos(cursos)).isEqualTo("origem == 'DOCUMENTO' && cursoId in [1,4]");
    }

    @Test
    void falhaNaBuscaViraRagIndisponivel() {
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenThrow(new RuntimeException("pgvector fora"));

        assertThatThrownBy(() -> busca.buscar("x")).isInstanceOf(RagIndisponivelException.class);
    }
}
