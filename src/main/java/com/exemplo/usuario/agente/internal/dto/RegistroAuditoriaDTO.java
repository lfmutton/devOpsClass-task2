package com.exemplo.usuario.agente.internal.dto;

import java.time.Instant;

import com.exemplo.usuario.agente.internal.domain.RegistroAuditoria;

public record RegistroAuditoriaDTO(
        Long id,
        Instant momento,
        String agente,
        Long colaboradorId,
        String consentimentoId,
        String acao,
        boolean permitido,
        String motivo) {

    public static RegistroAuditoriaDTO de(RegistroAuditoria r) {
        return new RegistroAuditoriaDTO(r.getId(), r.getMomento(), r.getAgente(), r.getColaboradorId(),
                r.getConsentimentoId(), r.getAcao(), r.isPermitido(), r.getMotivo());
    }
}
