package com.exemplo.usuario.treinamento.internal.repository;

import com.exemplo.usuario.treinamento.internal.domain.SolicitacaoTreinamento;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SolicitacaoTreinamentoRepository extends JpaRepository<SolicitacaoTreinamento, Long> {
}
