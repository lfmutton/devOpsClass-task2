package com.exemplo.usuario.agente.internal.dto;

import java.time.Instant;

import com.exemplo.usuario.agente.internal.domain.Lembrete;

// Lembrete de core-ferramentas.yaml
public record LembreteResponseDTO(Long id, String mensagem, Instant agendadoPara) {

    public static LembreteResponseDTO de(Lembrete l) {
        return new LembreteResponseDTO(l.getId(), l.getMensagem(), l.getAgendadoPara());
    }
}
