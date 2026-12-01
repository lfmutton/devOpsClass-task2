package com.exemplo.usuario.agente.internal.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import com.exemplo.usuario.agente.internal.domain.Consentimento;
import com.exemplo.usuario.agente.internal.domain.TarefaAgente;
import com.exemplo.usuario.agente.internal.dto.RegistroAuditoriaDTO;
import com.exemplo.usuario.agente.internal.dto.TarefaAgenteRequestDTO;
import com.exemplo.usuario.agente.internal.dto.TarefaAgenteResponseDTO;
import com.exemplo.usuario.agente.internal.mensageria.FilasAgente;
import com.exemplo.usuario.agente.internal.mensageria.TarefaAgenteMensagem;
import com.exemplo.usuario.agente.internal.repository.RegistroAuditoriaRepository;
import com.exemplo.usuario.agente.internal.repository.TarefaAgenteRepository;
import com.exemplo.usuario.agente.internal.seguranca.TokenAgente;
import com.exemplo.usuario.shared.outbox.Outbox;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TarefaAgenteService {

    private final TarefaAgenteRepository tarefas;
    private final ConsentimentoService consentimentos;
    private final TokenAgente tokens;
    private final Outbox outbox;
    private final RegistroAuditoriaRepository auditoria;

    public TarefaAgenteService(TarefaAgenteRepository tarefas, ConsentimentoService consentimentos,
                               TokenAgente tokens, Outbox outbox, RegistroAuditoriaRepository auditoria) {
        this.tarefas = tarefas;
        this.consentimentos = consentimentos;
        this.tokens = tokens;
        this.outbox = outbox;
        this.auditoria = auditoria;
    }

    // Grava a tarefa e a mensagem tarefa.agente juntas (outbox). O token leva so os
    // escopos que o colaborador consentiu.
    @Transactional
    public TarefaAgenteResponseDTO criar(TarefaAgenteRequestDTO dto) {
        TarefaAgente.Tipo tipo = paraTipo(dto.tipo());
        Consentimento consentimento = consentimentos.buscar(paraUuid(dto.consentimentoId()));
        Instant agora = Instant.now().truncatedTo(ChronoUnit.MILLIS);

        if (!consentimento.getColaboradorId().equals(dto.colaboradorId())) {
            throw new IllegalArgumentException("o consentimento e de outro colaborador");
        }
        if (!consentimento.ativo(agora)) {
            throw new IllegalArgumentException("consentimento revogado ou expirado");
        }

        TarefaAgente tarefa = tarefas.save(new TarefaAgente(dto.colaboradorId(), tipo, consentimento.getId(), agora));
        String token = tokens.emitir(tarefa, consentimento.getEscopos(), agora);

        var mensagem = new TarefaAgenteMensagem(UUID.randomUUID(), tarefa.getId(), tarefa.getColaboradorId(),
                tipo.name(), consentimento.getId().toString(), token);
        outbox.registrar(mensagem.id(), FilasAgente.TAREFA, mensagem);

        return TarefaAgenteResponseDTO.de(tarefa);
    }

    @Transactional(readOnly = true)
    public List<RegistroAuditoriaDTO> auditoria(Long colaboradorId) {
        var registros = colaboradorId == null
                ? auditoria.findTop100ByOrderByMomentoDesc()
                : auditoria.findTop100ByColaboradorIdOrderByMomentoDesc(colaboradorId);
        return registros.stream().map(RegistroAuditoriaDTO::de).toList();
    }

    private static TarefaAgente.Tipo paraTipo(String valor) {
        try {
            return TarefaAgente.Tipo.valueOf(valor.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("tipo invalido: use ORIENTACAO ou ACOMPANHAMENTO");
        }
    }

    private static UUID paraUuid(String valor) {
        try {
            return UUID.fromString(valor.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("consentimentoId invalido");
        }
    }
}
