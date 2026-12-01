package com.exemplo.usuario.treinamento.internal.mensageria;

import java.time.Instant;
import java.util.UUID;

// contracts/mensagens/treinamento.solicitado.schema.json (core -> ml)
public record TreinamentoSolicitadoMensagem(
        UUID id,
        Long solicitacaoId,
        String datasetRef,
        Instant solicitadoEm) {
}
