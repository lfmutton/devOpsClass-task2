# Plataforma de Formação Inteligente

Plataforma de educação corporativa:
- cadastra colaboradores e cursos;
- classifica o nível de cada colaborador com **Machine Learning**;
- recomenda cursos com **IA generativa (RAG)**;
- executa tarefas de orientação por meio de **agentes** com permissões restritas.

- **Código-fonte:** https://github.com/lfmutton/devOpsClass-task2
- **Histórico de commits:** https://github.com/lfmutton/devOpsClass-task2/commits/main

**Arquitetura:** monólito modular híbrido.
- **Core de negócio:** Spring Boot com Spring Modulith.
- **Serviços Python:** ML e avaliação do RAG.
- **Comunicação:** REST nas consultas síncronas e RabbitMQ nos processos longos.
- **Entrada:** um API Gateway (Nginx) é a porta única da aplicação.

**Sumário:**
1. [Como executar](#1-como-executar)
2. [C4 — Nível 1: Contexto](#2-c4--nível-1-contexto)
3. [C4 — Nível 2: Contêineres](#3-c4--nível-2-contêineres)
4. [C4 — Nível 3: Componentes](#4-c4--nível-3-componentes)
5. [C4 — Nível 4: Código](#5-c4--nível-4-código)
6. [Diagramas dinâmicos (fluxos principais)](#6-diagramas-dinâmicos-fluxos-principais)
7. [Mensageria (RabbitMQ)](#7-mensageria-rabbitmq)
8. [Requisitos e onde são atendidos](#8-requisitos-e-onde-são-atendidos)
9. [Estrutura do repositório](#9-estrutura-do-repositório)
10. [Testes](#10-testes)
11. [Documentação complementar](#11-documentação-complementar)

---

## 1. Como executar

Pré-requisito: Docker com Docker Compose. Na raiz do repositório:

```bash
docker compose up --build
```

Esse comando sobe a aplicação inteira: infraestrutura, core, gateway, ML e avaliação do RAG.
- **Não precisa de `.env`:** todas as variáveis têm valor padrão de desenvolvimento.
- **O `.env` é opcional:** copie o `.env.example` se quiser trocar senhas ou colocar a `LLM_API_KEY`.
- **Sem a chave da LLM**, tudo sobe normalmente e só o RAG (`/api/recomendacoes`) responde 503.

| Acesso | Endereço |
|---|---|
| **Aplicação (gateway, entrada única)** | http://localhost:8080 |
| Front-end | http://localhost:8080/index.html |
| Swagger do core | http://localhost:8080/swagger-ui.html |
| ML pelo gateway | http://localhost:8080/ml/health |
| ML direto (usado pelo teste de carga) | http://localhost:8000/health e http://localhost:8000/docs |
| Painel do RabbitMQ | http://localhost:15672 (usuário `plataforma`, senha `plataforma`) |
| pgAdmin | http://localhost:5050 (`admin@example.com` / `admin`) |
| PostgreSQL | `localhost:5432`, banco `plataforma_db` (`plataforma` / `plataforma`) |

**Login do core** (HTTP Basic, em `/api/**`): usuário `admin`, senha `123456`.

Para parar, use `docker compose down`. Para apagar também os dados (volumes), use `docker compose down -v`.

> **pgAdmin:** para registrar o servidor, use o host `postgres` (o nome do serviço no compose, e não `localhost`), a porta `5432` e as credenciais do banco acima.

---

## 2. C4 — Nível 1: Contexto

```mermaid
flowchart LR
    colab(["Colaborador<br/>[Pessoa]"])
    rh(["Gestor / RH<br/>[Pessoa]"])
    sistema["Plataforma de Formação Inteligente<br/>[Sistema]<br/>cursos, classificação, recomendação"]
    gemini["Google Gemini<br/>[Sistema externo]<br/>LLM"]
    agente["Agente de IA<br/>[Sistema externo]"]

    colab -- "consulta cursos e recomendações [HTTPS]" --> sistema
    rh -- "cadastra cursos e documentos [HTTPS]" --> sistema
    sistema -- "gera recomendações [HTTPS]" --> gemini
    sistema -- "envia tarefas [fila]" --> agente
    agente -- "usa ferramentas com consentimento [HTTPS]" --> sistema

    classDef pessoa fill:#08427b,color:#fff
    classDef sis fill:#1168bd,color:#fff
    classDef ext fill:#999,color:#fff
    class colab,rh pessoa
    class sistema sis
    class gemini,agente ext
```

**Legenda:** azul-escuro = pessoa · azul = nosso sistema · cinza = sistema externo

---

## 3. C4 — Nível 2: Contêineres

```mermaid
flowchart LR
    user(["Usuários<br/>[Pessoa]"])

    subgraph plataforma["docker compose up --build"]
        gw["Gateway<br/>[Nginx]<br/>porta única :8080"]
        core["Core<br/>[Java 21, Spring Boot]<br/>monólito modular"]
        ml["ml-service<br/>[Python, FastAPI]<br/>classifica nível"]
        worker["ml-worker<br/>[Python]<br/>treina o modelo"]
        rag["rag-evaluation<br/>[Python, RAGAS]<br/>avalia o RAG"]
        mq[["RabbitMQ<br/>[Fila]"]]
        db[("PostgreSQL + pgvector<br/>[Banco]")]
    end

    gemini["Google Gemini<br/>[Sistema externo]"]

    user -- "HTTP" --> gw
    gw -- "/api, front [HTTP]" --> core
    gw -- "/ml [HTTP]" --> ml
    core -- "lê e grava [JDBC]" --> db
    core -- "publica treinamento, avaliação, tarefas [AMQP]" --> mq
    mq -- "entrega status [AMQP]" --> core
    mq -- "entrega treinamento [AMQP]" --> worker
    mq -- "entrega avaliação [AMQP]" --> rag
    core -- "recomendação [HTTPS]" --> gemini
    rag -- "juiz das métricas [HTTPS]" --> gemini

    classDef c fill:#438dd5,color:#fff
    classDef ext fill:#999,color:#fff
    class gw,core,ml,worker,rag,mq,db c
    class gemini ext
    style user fill:#08427b,color:#fff
```

**Legenda:** azul = contêiner nosso · cinza = sistema externo · moldura = o que o `docker compose` sobe

---

## 4. C4 — Nível 3: Componentes

Os 11 módulos do core (Spring Modulith), agrupados por área.

```mermaid
flowchart TB
    gw["Gateway"]

    subgraph core["Core — monólito modular [Spring Modulith]"]
        negocio["Negócio<br/>usuario, curso, matricula,<br/>assinatura, mensalidade"]
        doc["documento<br/>documentos institucionais"]
        reco["recomendacao<br/>RAG + avaliação"]
        integra["Integração<br/>classificacao, treinamento, agente"]
        shared["shared<br/>segurança, erros, outbox"]
    end

    mq[["RabbitMQ"]]
    db[("PostgreSQL + pgvector")]
    gemini["Google Gemini"]

    gw -- "HTTP" --> negocio
    gw -- "HTTP" --> reco
    reco -- "indexa cursos [evento interno]" --> negocio
    reco -- "indexa documentos [evento interno]" --> doc
    reco -- "gera recomendação [HTTPS]" --> gemini
    negocio & doc & reco & integra --> shared
    shared -- "outbox publica [AMQP]" --> mq
    shared -- "JDBC" --> db

    classDef m fill:#85bbf0,color:#000
    classDef ext fill:#999,color:#fff
    class negocio,doc,reco,integra,shared m
    class gw,mq,db,gemini ext
```

**Legenda:** azul-claro = componente (módulo) · cinza = fora do core

---

## 5. C4 — Nível 4: Código

Recomendação por RAG.

```mermaid
classDiagram
    direction LR
    class RecomendacaoRestController {
        +recomendar(pedido)
    }
    class RecomendacaoService {
        +recomendar(pedido)
        -gerar(pedido, contexto)
    }
    class BuscaRag {
        buscar(consulta) ContextoRag
    }
    class ContextoRag {
        <<record>>
        cursos
        documentos
    }
    class PromptRecomendacao {
        consulta(pedido)
        mensagem(pedido, contexto)
    }
    class ValidadorRecomendacao {
        validar(sugestoes, contexto)
    }
    class TraceRecomendacao {
        de(pedido, contextos, resposta) RagTrace
    }
    class ChatClient {
        <<Spring AI → Gemini>>
    }
    class VectorStore {
        <<pgvector>>
    }

    RecomendacaoRestController --> RecomendacaoService
    RecomendacaoService --> BuscaRag : 1. recupera
    BuscaRag --> VectorStore
    BuscaRag ..> ContextoRag
    RecomendacaoService --> PromptRecomendacao : 2. monta prompt
    RecomendacaoService --> ChatClient : 3. gera
    RecomendacaoService --> ValidadorRecomendacao : 4. só cursos recuperados
    RecomendacaoService --> TraceRecomendacao : 5. grava evidência
```

**Fluxo:** busca os cursos e documentos no pgvector (R), o Gemini escolhe entre eles (G) e o validador descarta qualquer curso que não veio da busca. O trace fica gravado para a avaliação RAGAS.

---

## 6. Diagramas dinâmicos (fluxos principais)

### 6.1 Treinamento com o ML desligado (RNF02)

```mermaid
sequenceDiagram
    actor RH as Gestor / RH
    participant GW as Gateway
    participant C as Core (treinamento)
    participant DB as PostgreSQL
    participant MQ as RabbitMQ
    participant W as ml-worker
    participant API as ml-service

    RH->>GW: POST /api/treinamentos {datasetRef}
    GW->>C: encaminha
    C->>DB: grava solicitação PENDENTE + mensagem no outbox (1 transação)
    C-->>RH: 202 Accepted + Location
    C->>MQ: OutboxPublisher publica treinamento.solicitado
    Note over MQ,W: worker desligado: a mensagem espera na fila durável
    W->>MQ: worker volta e consome
    W->>MQ: treinamento.status EM_EXECUCAO
    W->>W: treina e salva v2, troca o LATEST
    W->>MQ: treinamento.status CONCLUIDO (v2)
    MQ->>C: listener atualiza a solicitação (idempotente)
    API->>API: próxima classificação já usa a v2 (sem reiniciar)
```

### 6.2 Recomendação de cursos (RAG)

```mermaid
sequenceDiagram
    actor U as Colaborador / RH
    participant GW as Gateway
    participant C as Core (recomendacao)
    participant V as pgvector
    participant G as Gemini
    participant MQ as RabbitMQ
    participant E as rag-evaluation

    U->>GW: POST /api/recomendacoes {nivel, competencias}
    GW->>C: encaminha (limite 5 req/s)
    C->>G: embedding da consulta
    C->>V: busca os trechos mais próximos (cursos e documentos)
    C->>G: gera a recomendação com os trechos como contexto
    C->>C: valida e guarda o trace (sem dados pessoais)
    C-->>U: cursos[{cursoId, titulo, motivo, fontes[]}]
    U->>C: POST /api/recomendacoes/traces/{id}/avaliacao
    C->>MQ: avaliacao.solicitada (outbox)
    MQ->>E: calcula as métricas RAGAS (Gemini como juiz)
    E->>MQ: avaliacao.status
    MQ->>C: atualiza a avaliação
```

### 6.3 Agente com consentimento (RNF03)

```mermaid
sequenceDiagram
    actor RH as Gestor / RH
    participant C as Core (agente)
    participant MQ as RabbitMQ
    participant A as Agente de IA

    RH->>C: POST /api/consentimentos (escopos e validade)
    RH->>C: POST /api/agentes/tarefas
    C->>C: gera JWT só com os escopos consentidos (2 h)
    C-->>RH: 202 Accepted
    C->>MQ: tarefa.agente {tarefaId, token, ...}
    MQ->>A: entrega a tarefa
    A->>C: POST /ferramentas/colaboradores/{id}/lembretes (Bearer token)
    C->>C: confere escopo + consentimento, grava a auditoria
    alt consentimento válido
        C-->>A: 2xx
    else sem consentimento ou revogado
        C-->>A: 403
    end
```

---

## 7. Mensageria (RabbitMQ)

Todas as mensagens passam pela exchange padrão (`""`), com a routing key igual ao nome da fila, e têm um `id` (UUID) para garantir idempotência. As filas são duráveis, e cada uma tem sua `<fila>.dlq`, configurada por `x-dead-letter-exchange=""` e `x-dead-letter-routing-key=<fila>.dlq`. Quem publica e quem consome declaram as filas com os mesmos argumentos.

| Fila | De → Para | Contrato | Uso |
|---|---|---|---|
| `treinamento.solicitado` | core → ml-worker | [schema](contracts/mensagens/treinamento.solicitado.schema.json) | Pedido de treino do modelo. Tem novas tentativas em `.retry.1..3` (2, 4 e 8 s) |
| `treinamento.status` | ml-worker → core | [schema](contracts/mensagens/treinamento.status.schema.json) | `EM_EXECUCAO` → `CONCLUIDO` (com `modeloVersao`) ou `FALHOU` (com `erro`) |
| `avaliacao.solicitada` | core → rag-evaluation | [schema](contracts/mensagens/avaliacao.solicitada.schema.json) | Pedido de avaliação RAGAS de um *trace* |
| `avaliacao.status` | rag-evaluation → core | [schema](contracts/mensagens/avaliacao.status.schema.json) | Resultado da avaliação |
| `tarefa.agente` | core → agente | [schema](contracts/mensagens/tarefa.agente.schema.json) | Tarefa com o token de escopo restrito |

Contratos REST: [contracts/ml-api.yaml](contracts/ml-api.yaml) (ML) e [contracts/core-ferramentas.yaml](contracts/core-ferramentas.yaml) (ferramentas dos agentes).

---

## 8. Requisitos e onde são atendidos

| Requisito | Como é atendido |
|---|---|
| **RF02** — classificação do nível | `ClassificacaoClient` (core) → `POST /classificacoes` (ml-service, regressão logística do scikit-learn) |
| **RF03** — recomendação de cursos | Módulo `recomendacao`: RAG com pgvector + Gemini, com fontes citadas, e avaliação offline com RAGAS (`rag-evaluation`) |
| **RF04** — agentes | Módulo `agente`: tarefas com token por tarefa e ferramentas em `/ferramentas/**` |
| **RF05** — treinamento do modelo | `POST /api/treinamentos` (202 + outbox) → `ml-worker` → nova versão usada sem reiniciar a API |
| **RNF01** — 95% das classificações em até 2 s com 300 usuários | ml-service leve (inferência em memória, 2 processos uvicorn) + teste de carga com Locust em [ml-service/loadtest/](ml-service/loadtest/) |
| **RNF02** — tolerância a falhas | Outbox, filas duráveis, *ack* manual, idempotência por `id`, novas tentativas com backoff, DLQ e circuit breaker com fallback no `ClassificacaoClient`. Um treino pedido com o ML desligado fica na fila e é concluído quando o worker volta |
| **RNF03** — segurança e privacidade | Agente só age por ferramentas, com escopo do token, consentimento (revogado = 403) e auditoria de toda chamada. Dados pessoais não vão para o Gemini (o trace guarda só nível e competências), e o modelo de ML não usa o `colaboradorId`. A chave da LLM fica fora do git |

---

## 9. Estrutura do repositório

```
├── src/                   Core (Spring Boot): módulos em src/main/java/com/exemplo/usuario/
│   └── main/resources/static/   front-end (index.html, recomendacoes.html, avaliacao-rag.html)
├── ml-service/            Serviço de ML (API + worker), testes e teste de carga
├── rag-evaluation/        Avaliação do RAG com RAGAS (worker da fila)
├── gateway/nginx.conf     API Gateway
├── contracts/             OpenAPI e JSON Schema das filas (fonte da verdade entre os serviços)
├── infra/postgres/init/   Criação da extensão pgvector
├── seed/                  Catálogo de exemplo (cursos e documentos) para carregar pela API
├── docs/                  ADR e evidências da refatoração para monólito modular
├── docker-compose.yml     Sobe tudo com: docker compose up --build
└── .env.example           Variáveis opcionais (sem valores reais)
```

---

## 10. Testes

| Parte | Comando | O que cobre |
|---|---|---|
| Core | `mvn test` | Unidade, API com MockMvc + H2 (sem RabbitMQ no perfil H2), WireMock para o ML, verificação dos módulos com Spring Modulith, 403 do agente sem consentimento |
| ml-service | `cd ml-service && pytest` | API, modelo, hot reload, worker e idempotência. Os testes de RabbitMQ rodam contra o broker do compose e são pulados se ele não estiver no ar |
| rag-evaluation | `cd rag-evaluation && pytest` | Worker da fila e cálculo das métricas |
| RNF01 | `cd ml-service/loadtest && locust --config rnf01.conf` | 300 usuários e p95 ≤ 2 s. O processo sai com código 1 se não atender |

---

## 11. Documentação complementar

- [ml-service/README.md](ml-service/README.md): serviço de ML em detalhe (modelo, hot reload, topologia das filas, teste de carga).
- [contracts/README.md](contracts/README.md): contratos e fluxo dos agentes.
- [docs/adr/ADR-001-monolito-modular.md](docs/adr/ADR-001-monolito-modular.md): decisão pelo monólito modular.
- [README-ARQUITETURA.md](README-ARQUITETURA.md) e [README-ESTUDO-CAMADAS.md](README-ESTUDO-CAMADAS.md): histórico da etapa anterior (refatoração do monólito em camadas para monólito modular).
