package com.exemplo.usuario.agente.internal.repository;

import java.util.List;
import java.util.UUID;

import com.exemplo.usuario.agente.internal.domain.Consentimento;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ConsentimentoRepository extends JpaRepository<Consentimento, UUID> {

    List<Consentimento> findByColaboradorIdOrderByConcedidoEmDesc(Long colaboradorId);
}
