package com.exemplo.usuario.agente.internal.repository;

import com.exemplo.usuario.agente.internal.domain.TarefaAgente;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TarefaAgenteRepository extends JpaRepository<TarefaAgente, Long> {
}
