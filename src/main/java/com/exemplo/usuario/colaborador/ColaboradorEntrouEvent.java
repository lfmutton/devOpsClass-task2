package com.exemplo.usuario.colaborador;

// Evento publicado a cada login bem-sucedido na home.
// O modulo usuario garante que o colaborador tenha o perfil de aluno: contas criadas antes do
// cadastro unico (sem perfil) ganham o perfil aqui. Se o perfil ja existe, nada acontece.
public record ColaboradorEntrouEvent(Long colaboradorId, String nome, String email) {
}
