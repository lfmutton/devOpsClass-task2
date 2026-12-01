package com.exemplo.usuario.recomendacao.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.exemplo.usuario.recomendacao.internal.dto.RecomendacaoRequestDTO;
import com.exemplo.usuario.recomendacao.internal.dto.RecomendacaoResponseDTO;
import com.exemplo.usuario.recomendacao.internal.service.RespostaGemini.Sugestao;
import com.exemplo.usuario.recomendacao.internal.domain.RagTrace;
import com.exemplo.usuario.recomendacao.internal.repository.RagTraceRepository;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

@ExtendWith(MockitoExtension.class)
class RecomendacaoServiceTest {

    @Mock
    private VectorStore vectorStore;

    @Mock
    private ChatClient.Builder chatClientBuilder;

    @Mock
    private RagTraceRepository traces;

    // RETURNS_DEEP_STUBS: permite simular a cadeia prompt().system().user().call().entity()
    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private ChatClient chatClient;

    private RecomendacaoService service;

    private final RecomendacaoRequestDTO pedido =
            new RecomendacaoRequestDTO(42L, "INICIANTE", List.of("sql"));

    private final List<Document> recuperados = List.of(
            new Document("Curso: SQL Avancado", Map.of("cursoId", 1, "titulo", "SQL Avancado")));

    @BeforeEach
    void setUp() {
        when(chatClientBuilder.build()).thenReturn(chatClient);
        service = new RecomendacaoService(vectorStore, chatClientBuilder, traces);
    }

    // 1a busca (cursos) e 2a busca (documentos) tem filtros diferentes
    private void buscaDevolve(List<Document> cursos, List<Document> documentos) {
        when(vectorStore.similaritySearch(argThat((SearchRequest b) -> b != null && !ehBuscaDeDocumentos(b))))
                .thenReturn(cursos);
        when(vectorStore.similaritySearch(argThat((SearchRequest b) -> b != null && ehBuscaDeDocumentos(b))))
                .thenReturn(documentos);
    }

    private static boolean ehBuscaDeDocumentos(SearchRequest busca) {
        return busca.getFilterExpression().toString().contains("DOCUMENTO");
    }

    private void geminiResponde(RespostaGemini resposta) {
        when(chatClient.prompt().system(anyString()).user(anyString()).call().entity(RespostaGemini.class))
                .thenReturn(resposta);
    }

    @Test
    void recomendaSoOsCursosQueVieramDaBusca() {
        buscaDevolve(recuperados, List.of());
        geminiResponde(new RespostaGemini(List.of(
                new Sugestao(1L, "Base para SQL"), new Sugestao(99L, "inventado"))));

        RecomendacaoResponseDTO resposta = service.recomendar(pedido);

        assertThat(resposta.cursos()).hasSize(1);
        assertThat(resposta.cursos().get(0).cursoId()).isEqualTo(1L);
    }

    @Test
    void buscaUsaAConsultaDoPedidoComTopK() {
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of());

        service.recomendar(pedido);

        ArgumentCaptor<SearchRequest> busca = ArgumentCaptor.forClass(SearchRequest.class);
        verify(vectorStore).similaritySearch(busca.capture());
        assertThat(busca.getValue().getQuery()).isEqualTo("Nivel INICIANTE. Competencias: sql");
        assertThat(busca.getValue().getTopK()).isEqualTo(BuscaRag.TOP_K);
    }

    @Test
    void buscaTrazSoCursosENaoTrechosDeDocumentos() {
        // documento geral nao tem cursoId: se viesse na busca, nao poderia virar recomendacao
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of());

        service.recomendar(pedido);

        ArgumentCaptor<SearchRequest> busca = ArgumentCaptor.forClass(SearchRequest.class);
        verify(vectorStore).similaritySearch(busca.capture());
        assertThat(busca.getValue().getFilterExpression()).isNotNull();
        assertThat(busca.getValue().getFilterExpression().toString()).contains("origem", "CURSO");
    }

    @Test
    void semCursosRecuperadosNaoChamaOGemini() {
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of());

        assertThat(service.recomendar(pedido).cursos()).isEmpty();
        verifyNoInteractions(chatClient);
    }

    @Test
    void respostaVaziaDoGeminiDevolveListaVazia() {
        buscaDevolve(recuperados, List.of());
        geminiResponde(null);

        assertThat(service.recomendar(pedido).cursos()).isEmpty();
    }

    @Test
    void falhaDoGeminiViraRagIndisponivel() {
        buscaDevolve(recuperados, List.of());
        when(chatClient.prompt().system(anyString()).user(anyString()).call().entity(RespostaGemini.class))
                .thenThrow(new RuntimeException("503 do Google"));

        assertThatThrownBy(() -> service.recomendar(pedido))
                .isInstanceOf(RagIndisponivelException.class);
    }

    @Test
    void falhaDaBuscaViraRagIndisponivel() {
        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenThrow(new RuntimeException("pgvector fora do ar"));

        assertThatThrownBy(() -> service.recomendar(pedido))
                .isInstanceOf(RagIndisponivelException.class);
    }

    @Test
    void deveGravarOTraceDaRecomendacao() {
        buscaDevolve(recuperados, List.of());
        geminiResponde(new RespostaGemini(List.of(new Sugestao(1L, "Base de SQL"))));

        service.recomendar(pedido);

        ArgumentCaptor<RagTrace> trace = ArgumentCaptor.forClass(RagTrace.class);
        verify(traces).save(trace.capture());
        assertThat(trace.getValue().getContextos()).containsExactly("Curso: SQL Avancado");
        assertThat(trace.getValue().getResposta()).contains("SQL Avancado").contains("Base de SQL");
    }

    @Test
    void documentosDeApoioVaoParaAsFontesEParaOTrace() {
        // o RAGAS precisa julgar a resposta contra TUDO o que o Gemini viu, inclusive a ementa
        var ementa = new Document("Documento: Ementa SQL. Trecho: Pre-requisito: SELECT basico",
                Map.of("cursoId", 1, "titulo", "Ementa SQL", "origem", "DOCUMENTO"));
        buscaDevolve(recuperados, List.of(ementa));
        geminiResponde(new RespostaGemini(List.of(new Sugestao(1L, "Exige SELECT basico"))));

        RecomendacaoResponseDTO resposta = service.recomendar(pedido);

        assertThat(resposta.cursos().get(0).fontes()).extracting("titulo").containsExactly("SQL Avancado", "Ementa SQL");
        ArgumentCaptor<RagTrace> trace = ArgumentCaptor.forClass(RagTrace.class);
        verify(traces).save(trace.capture());
        assertThat(trace.getValue().getContextos())
                .containsExactly("Curso: SQL Avancado", "Documento: Ementa SQL. Trecho: Pre-requisito: SELECT basico");
    }

    @Test
    void semCursosRecuperadosNaoGravaTrace() {
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of());

        service.recomendar(pedido);

        verifyNoInteractions(traces);
    }
}