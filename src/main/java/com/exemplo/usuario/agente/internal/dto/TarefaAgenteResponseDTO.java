package com.exemplo.usuario.agente.internal.dto;

import java.time.Instant;

import com.exemplo.usuario.agente.internal.domain.TarefaAgente;

// o token nao volta aqui: ele so vai na mensagem tarefa.agente
public record TarefaAgenteResponseDTO(
        Long id,
        Long colaboradorId,
        String tipo,
        String consentimentoId,
        Instant criadaEm) {

    public static TarefaAgenteResponseDTO de(TarefaAgente t) {
        return new TarefaAgenteResponseDTO(
                t.getId(), t.getColaboradorId(), t.getTipo().name(), t.getConsentimentoId().toString(), t.getCriadaEm());
    }
}
