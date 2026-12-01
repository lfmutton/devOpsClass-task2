package com.exemplo.usuario.agente.internal.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.exemplo.usuario.agente.internal.domain.Consentimento;
import com.exemplo.usuario.agente.internal.domain.EscopoFerramenta;
import com.exemplo.usuario.agente.internal.dto.ConsentimentoRequestDTO;
import com.exemplo.usuario.agente.internal.dto.ConsentimentoResponseDTO;
import com.exemplo.usuario.agente.internal.repository.ConsentimentoRepository;
import com.exemplo.usuario.shared.RecursoNaoEncontradoException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsentimentoService {

    private static final int VALIDADE_PADRAO_DIAS = 30;

    private final ConsentimentoRepository consentimentos;

    public ConsentimentoService(ConsentimentoRepository consentimentos) {
        this.consentimentos = consentimentos;
    }

    @Transactional
    public ConsentimentoResponseDTO conceder(ConsentimentoRequestDTO dto) {
        Set<EscopoFerramenta> escopos = new LinkedHashSet<>();
        dto.escopos().forEach(e -> escopos.add(EscopoFerramenta.de(e)));
        int dias = dto.validadeDias() == null ? VALIDADE_PADRAO_DIAS : dto.validadeDias();
        Instant agora = Instant.now().truncatedTo(ChronoUnit.MILLIS);

        Consentimento c = consentimentos.save(
                new Consentimento(dto.colaboradorId(), escopos, agora, agora.plus(dias, ChronoUnit.DAYS)));
        return ConsentimentoResponseDTO.de(c);
    }

    @Transactional
    public ConsentimentoResponseDTO revogar(UUID id) {
        Consentimento c = buscar(id);
        c.revogar(Instant.now());
        return ConsentimentoResponseDTO.de(c);
    }

    @Transactional(readOnly = true)
    public List<ConsentimentoResponseDTO> listar(Long colaboradorId) {
        return consentimentos.findByColaboradorIdOrderByConcedidoEmDesc(colaboradorId).stream()
                .map(ConsentimentoResponseDTO::de)
                .toList();
    }

    Consentimento buscar(UUID id) {
        return consentimentos.findById(id)
                .orElseThrow(RecursoNaoEncontradoException.com("Consentimento nao encontrado"));
    }
}
