package com.exemplo.usuario.agente.internal.repository;

import java.util.List;

import com.exemplo.usuario.agente.internal.domain.RegistroAuditoria;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RegistroAuditoriaRepository extends JpaRepository<RegistroAuditoria, Long> {

    List<RegistroAuditoria> findTop100ByOrderByMomentoDesc();

    List<RegistroAuditoria> findTop100ByColaboradorIdOrderByMomentoDesc(Long colaboradorId);
}
