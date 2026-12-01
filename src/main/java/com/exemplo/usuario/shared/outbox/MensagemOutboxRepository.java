package com.exemplo.usuario.shared.outbox;

import java.util.List;
import java.util.UUID;


import org.springframework.data.jpa.repository.JpaRepository;

public interface MensagemOutboxRepository extends JpaRepository<MensagemOutbox, UUID> {

    List<MensagemOutbox> findTop50ByEnviadaEmIsNullOrderByCriadaEmAsc();

    long countByEnviadaEmIsNull();
}
