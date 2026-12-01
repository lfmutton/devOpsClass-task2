package com.exemplo.usuario.treinamento.internal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// datasetRef e resolvido pelo ml dentro da pasta de datasets dele (ex.: datasets/avaliacoes.csv)
public record SolicitarTreinamentoDTO(
        @NotBlank(message = "datasetRef e obrigatorio")
        @Size(max = 255, message = "datasetRef muito longo")
        String datasetRef) {
}
