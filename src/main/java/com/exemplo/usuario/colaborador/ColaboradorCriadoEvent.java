package com.exemplo.usuario.colaborador;

// Evento publicado quando um colaborador cria a conta (home do site).
// O modulo usuario escuta e cria o perfil de aluno (plano, creditos, matriculas) com o mesmo e-mail,
// sem que o colaborador precise conhecer o modulo usuario. Roda na mesma transacao do cadastro.
public record ColaboradorCriadoEvent(Long colaboradorId, String nome, String email) {
}
