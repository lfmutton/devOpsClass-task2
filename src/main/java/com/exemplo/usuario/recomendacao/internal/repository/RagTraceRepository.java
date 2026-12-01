package com.exemplo.usuario.recomendacao.internal.repository;

import com.exemplo.usuario.recomendacao.internal.domain.RagTrace;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

// Repository dos traces do RAG (interno do modulo recomendacao).
// Do JpaRepository herdamos save(...), findById(...) e findAll().
public interface RagTraceRepository extends JpaRepository<RagTrace, Long> {

    // As 20 recomendacoes mais recentes (para escolher qual avaliar).
    List<RagTrace> findTop20ByOrderByIdDesc();
}