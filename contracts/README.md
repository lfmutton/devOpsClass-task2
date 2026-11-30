# contracts

Primeira versão, falta o grupo revisar.

- `ml-api.yaml`: `POST /classificacoes` (ml-service)
- `ia-api.yaml`: `POST /recomendacoes` (ia-service)
- `core-ferramentas.yaml`: endpoints que os agentes chamam no core
- `mensagens/`: JSON Schema das filas `treinamento.solicitado`, `treinamento.status`, `documento.publicado` e `tarefa.agente`

Toda mensagem tem `id` (uuid) pra dar pra ignorar duplicada. Os `examples` de cada schema servem pros testes e stubs.

## Falta decidir

- valores de `nivel` (coloquei INICIANTE / INTERMEDIARIO / AVANCADO)
- escala das respostas (coloquei 0 a 5)
- tipos de `tarefa.agente`
- quais ferramentas o agente precisa mesmo
- consentimento dentro do token (`consentimento_id`) ou em header separado
