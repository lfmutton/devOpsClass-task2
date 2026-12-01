// Modulo AGENTE (RF04, RNF03).
// - consentimento do colaborador (o que o agente pode fazer e ate quando);
// - tarefas: o core cria a tarefa, gera um token com escopo restrito e publica tarefa.agente;
// - ferramentas (/ferramentas/**): unico jeito do agente mexer em dados do core.
//   Toda chamada confere token + consentimento e vai pra auditoria (permitida ou negada).
// Contrato: contracts/core-ferramentas.yaml e contracts/mensagens/tarefa.agente.schema.json.
// Dependencias permitidas: shared.
package com.exemplo.usuario.agente;
