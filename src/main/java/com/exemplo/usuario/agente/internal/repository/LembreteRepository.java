package com.exemplo.usuario.agente.internal.repository;

import java.util.List;

import com.exemplo.usuario.agente.internal.domain.Lembrete;

import org.springframework.data.jpa.repository.JpaRepository;

public interface LembreteRepository extends JpaRepository<Lembrete, Long> {

    List<Lembrete> findByColaboradorIdOrderByAgendadoParaAsc(Long colaboradorId);
}
