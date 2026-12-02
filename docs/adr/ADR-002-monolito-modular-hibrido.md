# ADR-002 — Monólito modular híbrido com serviços de IA independentes

- **Status:** Aceita
- **Data:** 2026-12-01

## Contexto

O SmartSea junta regras de negócio (cadastro, cursos, matrículas, documentos, agentes) com IA (classificação por ML, treinamento e avaliação do RAG). A classificação precisa ser rápida sob carga (ASR-2), o treinamento tem que ser aceito mesmo com o ML fora (ASR-1) e os agentes não podem acessar dados sem consentimento (ASR-3). A equipe é pequena e tudo precisa subir com um `docker compose up --build`.

## Decisão

- **Core em monólito modular** (Spring Boot + Spring Modulith, um PostgreSQL com pgvector) para o negócio, o RAG e os agentes.
- **Serviços de IA em Python separados:** `ml-service`, `ml-worker` e `rag-evaluation`.
- **REST** quando quem chama precisa da resposta (classificação, recomendação, ferramentas dos agentes); **RabbitMQ** quando o trabalho é demorado ou precisa sobreviver a falhas (treinamento, avaliação, tarefas dos agentes).
- **Gateway Nginx** como única entrada.

Alternativa descartada: **microsserviços para tudo**. Escalaria cada parte sozinha, mas traria consistência eventual no cadastro e infraestrutura demais para quatro pessoas.

## Consequências

**Positivas:** operação simples (um comando sobe tudo), consistência transacional no core e ML escalando e falhando sem derrubar o resto.

**Negativas (trade-offs):**
- **O core escala inteiro.** Se o RAG tiver muita carga, sobe a aplicação toda. Mitigação: as fronteiras testadas permitem extrair o módulo e mudar só a rota no gateway.
- **Banco compartilhado no core.** Os módulos não podem fazer join entre si e conversam por API pública, o que gera mais consultas.
- **Duas stacks (Java e Python) e um broker para manter.** Mitigação: contratos versionados em `contracts/`.
- **Mensageria deixa o fluxo mais difícil de acompanhar.** O resultado do treinamento chega depois (`202` e status), e é preciso cuidar de outbox, idempotência e DLQ.
- **O RAG divide recursos com o cadastro.** Uma lentidão do LLM pode afetar o core. Mitigação: timeout, `503` e limite de requisições no gateway.
