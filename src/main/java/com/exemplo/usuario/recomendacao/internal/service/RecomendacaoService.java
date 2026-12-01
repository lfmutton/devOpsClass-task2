package com.exemplo.usuario.recomendacao.internal.service;

import com.exemplo.usuario.recomendacao.internal.dto.RecomendacaoRequestDTO;
import com.exemplo.usuario.recomendacao.internal.dto.RecomendacaoResponseDTO;
import com.exemplo.usuario.recomendacao.internal.repository.RagTraceRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;


@Service
@Profile("postgres")
@ConditionalOnProperty(name = "plataforma.rag.habilitado", havingValue = "true", matchIfMissing = true)
public class RecomendacaoService {

    static final int TOP_K = 5;
    static final String FILTRO_CURSOS = "origem == 'CURSO'";

    private final VectorStore vectorStore;
    private final ChatClient chatClient;
    private final RagTraceRepository traces;

    // O Spring AI entrega um ChatClient.Builder ja configurado com o Gemini.
    // O RagTraceRepository guarda a evidencia de cada recomendacao para a avaliacao (RAGAS).
    public RecomendacaoService(VectorStore vectorStore, ChatClient.Builder chatClientBuilder,
                               RagTraceRepository traces) {
        this.vectorStore = vectorStore;
        this.chatClient = chatClientBuilder.build();
        this.traces = traces;
    }

    public RecomendacaoResponseDTO recomendar(RecomendacaoRequestDTO pedido) {
        List<Document> recuperados = buscar(pedido);
        if (recuperados.isEmpty()) {
            return new RecomendacaoResponseDTO(List.of());
        }
        List<RespostaGemini.Sugestao> sugestoes = gerar(pedido, recuperados);
        RecomendacaoResponseDTO resposta =
                new RecomendacaoResponseDTO(ValidadorRecomendacao.validar(sugestoes, recuperados));
        // Guarda a evidencia (pergunta, contextos e resposta) para o servico de avaliacao.
        traces.save(TraceRecomendacao.de(pedido, recuperados, resposta));
        return resposta;
    }

    // R do RAG: busca por similaridade (gera o embedding da consulta com o Gemini).
    // So cursos: os trechos de documentos tambem estao no pgvector, mas nao sao cursos
    // (um documento geral nem tem cursoId) e nao podem virar recomendacao.
    private List<Document> buscar(RecomendacaoRequestDTO pedido) {
        try {
            return vectorStore.similaritySearch(SearchRequest.builder()
                    .query(PromptRecomendacao.consulta(pedido))
                    .topK(TOP_K)
                    .filterExpression(FILTRO_CURSOS)
                    .build());
        } catch (RuntimeException e) {
            throw new RagIndisponivelException("Busca semantica indisponivel", e);
        }
    }

    // G do RAG: o Gemini escolhe entre os cursos recuperados e devolve JSON no formato RespostaGemini.
    private List<RespostaGemini.Sugestao> gerar(RecomendacaoRequestDTO pedido, List<Document> recuperados) {
        RespostaGemini resposta;
        try {
            resposta = chatClient.prompt()
                    .system(PromptRecomendacao.REGRAS)
                    .user(PromptRecomendacao.mensagem(pedido, recuperados))
                    .call()
                    .entity(RespostaGemini.class);
        } catch (RuntimeException e) {
            throw new RagIndisponivelException("Gemini indisponivel", e);
        }
        return Optional.ofNullable(resposta).map(RespostaGemini::cursos).orElse(List.of());
    }
}