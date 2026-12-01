package com.exemplo.usuario.agente.internal.mensageria;

import java.util.UUID;

// contracts/mensagens/tarefa.agente.schema.json (core -> quem executa os agentes)
// token: JWT com escopo restrito pro agente chamar /ferramentas/** dessa tarefa
public record TarefaAgenteMensagem(
        UUID id,
        Long tarefaId,
        Long colaboradorId,
        String tipo,
        String consentimentoId,
        String token) {
}
