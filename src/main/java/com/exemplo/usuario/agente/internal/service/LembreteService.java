package com.exemplo.usuario.agente.internal.service;

import java.time.Instant;

import com.exemplo.usuario.agente.internal.domain.Lembrete;
import com.exemplo.usuario.agente.internal.dto.LembreteRequestDTO;
import com.exemplo.usuario.agente.internal.dto.LembreteResponseDTO;
import com.exemplo.usuario.agente.internal.repository.LembreteRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LembreteService {

    private final LembreteRepository lembretes;

    public LembreteService(LembreteRepository lembretes) {
        this.lembretes = lembretes;
    }

    @Transactional
    public LembreteResponseDTO criar(Long colaboradorId, LembreteRequestDTO dto, String agente) {
        if (!dto.agendadoPara().isAfter(Instant.now())) {
            throw new IllegalArgumentException("agendadoPara tem que ser no futuro");
        }
        Lembrete salvo = lembretes.save(
                new Lembrete(colaboradorId, dto.mensagem(), dto.agendadoPara(), agente, Instant.now()));
        return LembreteResponseDTO.de(salvo);
    }
}
