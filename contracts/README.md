# contracts

- `ml-api.yaml`: `POST /classificacoes` (ml-service)
- `core-ferramentas.yaml`: endpoints que os agentes chamam no core
- `mensagens/`: JSON Schema das filas `treinamento.solicitado`, `treinamento.status`, `tarefa.agente`, `avaliacao.solicitada` e `avaliacao.status`

Avaliação do RAG (RAGAS): o core grava a avaliação como PENDENTE e publica `avaliacao.solicitada` pelo outbox; o `rag-evaluation` consome (uma por vez, com retry para 429/5xx/timeout) e responde em `avaliacao.status` (EM_EXECUCAO, CONCLUIDA com as notas, FALHOU com o erro). Mesmo padrão do treinamento.

Toda mensagem tem `id` (uuid) pra dar pra ignorar duplicada. Os `examples` de cada schema servem pros testes e stubs.

O RAG virou o módulo `recomendacao` do core (`POST /api/recomendacoes`), então saíram o `ia-api.yaml` e a fila `documento.publicado`. Documento novo agora é evento interno do core.

## Agentes (módulo `agente` do core)

1. O colaborador dá o consentimento: `POST /api/consentimentos` com os escopos e a validade.
2. Alguém cria a tarefa: `POST /api/agentes/tarefas`. O core publica `tarefa.agente` com um `token` JWT só com os escopos consentidos (vale 2h).
3. O agente chama `/ferramentas/...` com `Authorization: Bearer <token>`. A cada chamada o core confere o escopo, o colaborador e se o consentimento ainda vale (revogou = 403 na hora), e grava na auditoria (`GET /api/agentes/auditoria`).

Mudei o `tarefa.agente`: entraram `tarefaId` e `token`. Precisa do ok de quem for consumir.

Pronto: `POST .../lembretes`. Ainda não: `perfil` e `recomendacoes` (dependem do módulo `avaliacao`).

## Falta decidir

- quem consome `tarefa.agente` agora que não tem mais ia-service
- tipos de `tarefa.agente` (coloquei ORIENTACAO e ACOMPANHAMENTO)
- quais ferramentas o agente precisa mesmo
