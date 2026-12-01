package com.exemplo.usuario.colaborador.internal.repository;

import com.exemplo.usuario.colaborador.internal.domain.CredencialColaborador;

import org.springframework.data.jpa.repository.JpaRepository;

// Repository das senhas (hash) dos colaboradores; a chave e o id do colaborador.
public interface CredencialColaboradorRepository extends JpaRepository<CredencialColaborador, Long> {
}
