package com.exemplo.usuario.recomendacao.internal.service;

import com.exemplo.usuario.recomendacao.internal.dto.RecomendacaoRequestDTO;
import com.exemplo.usuario.recomendacao.internal.dto.RecomendacaoResponseDTO;
import com.exemplo.usuario.recomendacao.internal.repository.RagTraceRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;


@Service
@Profile("postgres")
@ConditionalOnProperty(name = "plataforma.rag.habilitado", havingValue = "true", matchIfMissing = true)
public class RecomendacaoService {

    private final BuscaRag busca;
    private final ChatClient chatClient;
    private final RagTraceRepository traces;

    // O Spring AI entrega um ChatClient.Builder ja configurado com o Gemini.
    // O RagTraceRepository guarda a evidencia de cada recomendacao para a avaliacao (RAGAS).
    public RecomendacaoService(VectorStore vectorStore, ChatClient.Builder chatClientBuilder,
                               RagTraceRepository traces) {
        this.busca = new BuscaRag(vectorStore);
        this.chatClient = chatClientBuilder.build();
        this.traces = traces;
    }

    public RecomendacaoResponseDTO recomendar(RecomendacaoRequestDTO pedido) {
        // R do RAG: cursos candidatos + trechos de documentos desses cursos (ver BuscaRag).
        ContextoRag contexto = busca.buscar(PromptRecomendacao.consulta(pedido));
        if (contexto.cursos().isEmpty()) {
            return new RecomendacaoResponseDTO(List.of());
        }
        List<RespostaGemini.Sugestao> sugestoes = gerar(pedido, contexto);
        RecomendacaoResponseDTO resposta =
                new RecomendacaoResponseDTO(ValidadorRecomendacao.validar(sugestoes, contexto));
        // Guarda a evidencia (pergunta, contextos e resposta) para o servico de avaliacao.
        traces.save(TraceRecomendacao.de(pedido, contexto.todos(), resposta));
        return resposta;
    }

    // G do RAG: o Gemini escolhe entre os cursos recuperados e devolve JSON no formato RespostaGemini.
    private List<RespostaGemini.Sugestao> gerar(RecomendacaoRequestDTO pedido, ContextoRag contexto) {
        RespostaGemini resposta;
        try {
            resposta = chatClient.prompt()
                    .system(PromptRecomendacao.REGRAS)
                    .user(PromptRecomendacao.mensagem(pedido, contexto))
                    .call()
                    .entity(RespostaGemini.class);
        } catch (RuntimeException e) {
            throw new RagIndisponivelException("Gemini indisponivel", e);
        }
        return Optional.ofNullable(resposta).map(RespostaGemini::cursos).orElse(List.of());
    }
}
