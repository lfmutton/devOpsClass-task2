package com.exemplo.usuario.recomendacao.internal.mensageria;

import java.util.Map;
import java.util.UUID;

// contracts/mensagens/avaliacao.status.schema.json (rag-evaluation -> core).
// status: EM_EXECUCAO, CONCLUIDA (com notas) ou FALHOU (com erro).
public record AvaliacaoStatusMensagem(
        UUID id,
        UUID avaliacaoId,
        String status,
        Map<String, Double> notas,
        String erro) {

    static final int MAXIMO_ERRO = 1000;

    // a coluna erro tem 1000 caracteres; o erro do Gemini as vezes vem bem maior
    public String erroLimitado() {
        return erro == null || erro.length() <= MAXIMO_ERRO ? erro : erro.substring(0, MAXIMO_ERRO);
    }
}
