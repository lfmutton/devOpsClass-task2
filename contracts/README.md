# contracts

- `ml-api.yaml`: `POST /classificacoes` (ml-service)
- `core-ferramentas.yaml`: endpoints que os agentes chamam no core
- `mensagens/`: JSON Schema das filas `treinamento.solicitado`, `treinamento.status` e `tarefa.agente`

Toda mensagem tem `id` (uuid) pra dar pra ignorar duplicada. Os `examples` de cada schema servem pros testes e stubs.

O RAG virou o módulo `recomendacao` do core (`POST /api/recomendacoes`), então saíram o `ia-api.yaml` e a fila `documento.publicado`. Documento novo agora é evento interno do core.

## Falta decidir

- tipos de `tarefa.agente`
- quem consome `tarefa.agente` agora que não tem mais ia-service
- quais ferramentas o agente precisa mesmo
- consentimento dentro do token (`consentimento_id`) ou em header separado
