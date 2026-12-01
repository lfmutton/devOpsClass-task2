package com.exemplo.usuario.treinamento.internal.mensageria;

import java.util.UUID;

// contracts/mensagens/treinamento.status.schema.json (ml -> core)
public record TreinamentoStatusMensagem(
        UUID id,
        Long solicitacaoId,
        String status,
        String modeloVersao,
        String erro) {
}
