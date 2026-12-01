package com.exemplo.usuario.agente.internal.dto;

import java.time.Instant;
import java.util.List;

import com.exemplo.usuario.agente.internal.domain.Consentimento;
import com.exemplo.usuario.agente.internal.domain.EscopoFerramenta;

public record ConsentimentoResponseDTO(
        String id,
        Long colaboradorId,
        List<String> escopos,
        Instant concedidoEm,
        Instant expiraEm,
        Instant revogadoEm,
        boolean ativo) {

    public static ConsentimentoResponseDTO de(Consentimento c) {
        return new ConsentimentoResponseDTO(
                c.getId().toString(),
                c.getColaboradorId(),
                c.getEscopos().stream().map(EscopoFerramenta::valor).toList(),
                c.getConcedidoEm(),
                c.getExpiraEm(),
                c.getRevogadoEm(),
                c.ativo(Instant.now()));
    }
}
