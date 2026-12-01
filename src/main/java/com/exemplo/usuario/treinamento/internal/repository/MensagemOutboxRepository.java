package com.exemplo.usuario.treinamento.internal.repository;

import java.util.List;
import java.util.UUID;

import com.exemplo.usuario.treinamento.internal.domain.MensagemOutbox;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MensagemOutboxRepository extends JpaRepository<MensagemOutbox, UUID> {

    List<MensagemOutbox> findTop50ByEnviadaEmIsNullOrderByCriadaEmAsc();

    long countByEnviadaEmIsNull();
}
