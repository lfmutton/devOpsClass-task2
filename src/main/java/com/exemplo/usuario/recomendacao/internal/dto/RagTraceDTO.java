package com.exemplo.usuario.recomendacao.internal.dto;

import com.exemplo.usuario.recomendacao.internal.domain.RagTrace;
import java.time.Instant;
import java.util.List;

// Trace de uma recomendacao, para escolher qual mandar para a avaliacao RAGAS.
public record RagTraceDTO(Long id, String pergunta, List<String> contextos, String resposta, Instant criadoEm) {

    public static RagTraceDTO de(RagTrace trace) {
        return new RagTraceDTO(trace.getId(), trace.getPergunta(), trace.getContextos(),
                trace.getResposta(), trace.getCriadoEm());
    }
}
