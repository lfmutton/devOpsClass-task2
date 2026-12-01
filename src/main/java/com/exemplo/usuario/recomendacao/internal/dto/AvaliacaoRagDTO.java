package com.exemplo.usuario.recomendacao.internal.dto;

import com.exemplo.usuario.recomendacao.internal.domain.StatusAvaliacao;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.Map;

// Avaliacao RAGAS de uma recomendacao, como o front ve.
// notas so vem quando CONCLUIDA (nota null = o RAGAS nao calculou); erro so quando FALHOU.
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AvaliacaoRagDTO(
        String id,
        Long traceId,
        StatusAvaliacao status,
        boolean comReferencia,
        Map<String, Double> notas,
        String erro,
        Instant solicitadaEm,
        Instant atualizadaEm) {

    // comReferencia sai do texto da referencia (vazia = sem referencia)
    public static AvaliacaoRagDTO de(String id, Long traceId, StatusAvaliacao status, String referencia,
                                     Map<String, Double> notas, String erro, Instant solicitadaEm,
                                     Instant atualizadaEm) {
        return new AvaliacaoRagDTO(id, traceId, status, !referencia.isEmpty(), notas, erro, solicitadaEm,
                atualizadaEm);
    }
}
