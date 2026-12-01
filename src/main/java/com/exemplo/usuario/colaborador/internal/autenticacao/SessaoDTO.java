package com.exemplo.usuario.colaborador.internal.autenticacao;

import java.time.Instant;

// Saida do login: o JWT (mandar em Authorization: Bearer <token>) e quem entrou.
public record SessaoDTO(String token, Instant expiraEm, Long colaboradorId, String nome) {
}
