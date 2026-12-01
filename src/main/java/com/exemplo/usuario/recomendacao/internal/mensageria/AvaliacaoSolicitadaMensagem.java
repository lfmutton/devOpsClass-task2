package com.exemplo.usuario.recomendacao.internal.mensageria;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

// contracts/mensagens/avaliacao.solicitada.schema.json (core -> rag-evaluation).
// id = id da mensagem (o rag-evaluation ignora repetida); avaliacaoId = a avaliacao no core.
// Sem dados pessoais (RNF03): a pergunta do trace e so nivel e competencias.
public record AvaliacaoSolicitadaMensagem(
        UUID id,
        UUID avaliacaoId,
        Long traceId,
        String pergunta,
        String resposta,
        List<String> contextos,
        String referencia,
        Instant solicitadaEm) {
}
