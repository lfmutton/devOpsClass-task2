package com.exemplo.usuario.agente.internal.seguranca;

import java.time.Instant;

import com.exemplo.usuario.agente.internal.domain.RegistroAuditoria;
import com.exemplo.usuario.agente.internal.repository.RegistroAuditoriaRepository;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AuditoriaAgente {

    private final RegistroAuditoriaRepository registros;

    public AuditoriaAgente(RegistroAuditoriaRepository registros) {
        this.registros = registros;
    }

    // transacao propria: o registro fica mesmo quando a chamada e negada (excecao)
    // ou quando a acao da ferramenta da rollback depois
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrar(String agente, Long colaboradorId, String consentimentoId,
                          String acao, boolean permitido, String motivo) {
        registros.save(new RegistroAuditoria(
                Instant.now(), agente, colaboradorId, consentimentoId, acao, permitido, motivo));
    }
}
