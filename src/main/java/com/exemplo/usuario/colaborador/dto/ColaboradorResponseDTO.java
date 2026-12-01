package com.exemplo.usuario.colaborador.dto;

// DTO de saida da API para colaborador.
// O Jackson serializa como {"id", "nome", "email", "cargo", "area"}.
public record ColaboradorResponseDTO(Long id, String nome, String email, String cargo, String area) {
}
