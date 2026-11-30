package com.exemplo.usuario.recomendacao.internal.service;

import com.exemplo.usuario.recomendacao.internal.domain.RagTrace;
import com.exemplo.usuario.recomendacao.internal.dto.RecomendacaoRequestDTO;
import com.exemplo.usuario.recomendacao.internal.dto.RecomendacaoResponseDTO;
import java.util.List;
import org.springframework.ai.document.Document;

// Monta o RagTrace de uma recomendacao (a evidencia para o RAGAS).
// Fica separado do RecomendacaoService para manter a complexidade de cada classe baixa.
final class TraceRecomendacao {

    static final String SEM_RECOMENDACAO = "Nenhuma recomendacao";

    private TraceRecomendacao() {
    }

    static RagTrace de(RecomendacaoRequestDTO pedido, List<Document> recuperados,
                       RecomendacaoResponseDTO resposta) {
        return new RagTrace(
                // Pergunta = a mesma consulta enviada ao pgvector: so nivel e competencias (RNF03).
                PromptRecomendacao.consulta(pedido),
                // Contextos = TODOS os trechos recuperados, nao so os dos cursos escolhidos.
                recuperados.stream().map(Document::getText).toList(),
                texto(resposta));
    }

    static String texto(RecomendacaoResponseDTO resposta) {
        return resposta.cursos().stream()
                .map(c -> "Curso: " + c.titulo() + ". Motivo: " + c.motivo())
                .reduce((a, b) -> a + "\n" + b)
                .orElse(SEM_RECOMENDACAO);
    }
}