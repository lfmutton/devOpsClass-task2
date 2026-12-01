package com.exemplo.usuario.treinamento.internal.dto;

import java.time.Instant;

import com.exemplo.usuario.treinamento.internal.domain.SolicitacaoTreinamento;

public record SolicitacaoTreinamentoResponseDTO(
        Long id,
        String datasetRef,
        String status,
        String modeloVersao,
        String erro,
        Instant solicitadoEm,
        Instant atualizadoEm) {

    public static SolicitacaoTreinamentoResponseDTO de(SolicitacaoTreinamento s) {
        return new SolicitacaoTreinamentoResponseDTO(
                s.getId(),
                s.getDatasetRef(),
                s.getStatus().name(),
                s.getModeloVersao(),
                s.getErro(),
                s.getSolicitadoEm(),
                s.getAtualizadoEm());
    }
}
