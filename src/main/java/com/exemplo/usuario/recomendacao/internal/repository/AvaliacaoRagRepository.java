package com.exemplo.usuario.recomendacao.internal.repository;

import com.exemplo.usuario.recomendacao.internal.domain.AvaliacaoRag;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AvaliacaoRagRepository extends JpaRepository<AvaliacaoRag, UUID> {

    // As 50 avaliacoes mais recentes (painel do front).
    List<AvaliacaoRag> findTop50ByOrderBySolicitadaEmDesc();
}
