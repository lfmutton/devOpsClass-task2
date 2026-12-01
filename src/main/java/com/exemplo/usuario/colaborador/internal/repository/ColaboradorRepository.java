package com.exemplo.usuario.colaborador.internal.repository;

import com.exemplo.usuario.colaborador.internal.domain.Colaborador;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

// Repository de Colaborador (interno do modulo colaborador).
// E public porque o ColaboradorService (pacote base do modulo) precisa injeta-lo.
public interface ColaboradorRepository extends JpaRepository<Colaborador, Long> {

    // email e um @Embedded (EmailColaborador.valor): o Spring Data navega por "email.valor".
    boolean existsByEmailValor(String email);

    // login: procura pelo e-mail ja normalizado (minusculo, sem espacos)
    Optional<Colaborador> findByEmailValor(String email);
}
