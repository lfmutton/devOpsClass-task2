# SmartSea

O **SmartSea** é uma plataforma de educação corporativa que:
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
- [Equipe e contribuições](#equipe-e-contribuições)
1. [Como executar](#1-como-executar)
2. [C4 — Nível 1: Contexto](#2-c4--nível-1-contexto)
3. [C4 — Nível 2: Contêineres](#3-c4--nível-2-contêineres)
4. [C4 — Nível 3: Componentes](#4-c4--nível-3-componentes)
5. [C4 — Nível 4: Código](#5-c4--nível-4-código)
6. [Diagramas dinâmicos (fluxos principais)](#6-diagramas-dinâmicos-fluxos-principais)
7. [Mensageria (RabbitMQ)](#7-mensageria-rabbitmq)
8. [Requisitos e onde são atendidos](#8-requisitos-e-onde-são-atendidos)
9. [Requisitos arquiteturalmente significativos (ASRs)](#9-requisitos-arquiteturalmente-significativos-asrs)
10. [Registro de decisão (ADR)](#10-registro-de-decisão-adr)
11. [Estrutura do repositório](#11-estrutura-do-repositório)
12. [Testes](#12-testes)
13. [Documentação complementar](#13-documentação-complementar)

---

## Equipe e contribuições

Cada integrante foi dono de uma parte da arquitetura. Abaixo está quem fez o quê, por requisito, e onde está o código. O histórico completo está nos [commits](https://github.com/lfmutton/devOpsClass-task2/commits/main) e nos pull requests.

| Integrante | GitHub | Responsabilidade | Requisitos |
|---|---|---|---|
| Luís Mutton — RA _222287_ | [lfmutton](https://github.com/lfmutton) | RAG, avaliação do RAG, gateway, login e home | RF01 (login e home), RF03, RNF02, RNF03, RNF04 |
| Lucas — RA _200354_ | [lvt10](https://github.com/lvt10) | Infraestrutura, contratos, mensageria, treinamento e agentes | RF02 (integração), RF04, RF05, RNF01, RNF02, RNF03 |
| William (Will) — RA _235149_ | [WilliamRDias](https://github.com/WilliamRDias) | Machine Learning e cadastro de colaboradores | RF01, RF02, RF05, RNF01 |
| Aliffer — RA _235401_ | [alifferleonn](https://github.com/alifferleonn) | Documentos institucionais e front-end | RF03 (base de documentos), front-end |

### Luís Mutton — RAG, avaliação, gateway e login

**Na documentação da arquitetura**
- C4 simplificado com tipos e tecnologias, e o nível 4 (código) do fluxo do RAG.
- Justificativa do API Gateway e do `docker compose up --build` como comando único.
- Na etapa anterior: README arquitetural do monólito modular e o [ADR-001](docs/adr/ADR-001-monolito-modular.md).

**Código desenvolvido**

| Requisito | O que foi feito | Onde |
|---|---|---|
| **RF03** — recomendação de cursos | RAG com Spring AI: busca no pgvector (cursos e documentos de apoio), prompt, geração com Gemini e validador que descarta cursos que não vieram da busca. `POST /api/recomendacoes`, com 503 quando o LLM cai | `src/main/java/.../recomendacao/` (`RecomendacaoService`, `BuscaRag`, `PromptRecomendacao`, `ValidadorRecomendacao`) |
| **RF03** — indexação | Cada curso novo (`CursoCriadoEvent`) e cada documento publicado (`DocumentoPublicadoEvent`) é indexado no pgvector | `recomendacao/internal/service/Indexacao*` |
| **RF03** — qualidade do RAG | Trace de cada recomendação, avaliação RAGAS (faithfulness, relevância) com o Gemini como juiz, catálogo de 20 cursos e conjunto fixo de 15 pedidos | `rag-evaluation/`, `seed/`, `recomendacao/internal/domain/RagTrace` |
| **RNF02** — tolerância a falhas | Avaliação pedida pela fila `avaliacao.solicitada` (outbox), worker Python com retry (30/60/120 s), DLQ e idempotência; o core consome `avaliacao.status` | `rag-evaluation/worker/`, `recomendacao/internal/mensageria/` |
| **RNF03** — privacidade | O trace e o prompt não levam nome nem id do colaborador | `TraceRecomendacao`, `PromptRecomendacao` |
| **RF01** — login e home | Home com as abas Entrar e Cadastrar, login com **JWT**, cadastro único (o colaborador e o seu perfil de aluno têm o mesmo id) e matrícula de quem está logado | `shared/TokenUsuario`, `colaborador/internal/autenticacao/`, `usuario/internal/service/PerfilDoColaboradorListener`, `matricula/.../MinhasMatriculasService`, `static/index.html`, `static/js/sessao.js` |
| **RNF04** / entrada única | API Gateway Nginx (porta 8080, limite de requisições no RAG) e compose que sobe tudo sem `.env` | `gateway/nginx.conf`, `docker-compose.yml` |
| Front-end do RAG | Páginas de recomendação e de avaliação do RAG | `static/recomendacoes.html`, `static/avaliacao-rag.html` |

### Lucas — infraestrutura, mensageria, treinamento e agentes

**Na documentação da arquitetura**
- Contratos entre os serviços: OpenAPI do ML e das ferramentas dos agentes, e JSON Schema de todas as filas.
- Fluxo dos agentes e topologia das filas ([contracts/README.md](contracts/README.md)).

**Código desenvolvido**

| Requisito | O que foi feito | Onde |
|---|---|---|
| Infraestrutura | Compose com PostgreSQL + pgvector, RabbitMQ e pgAdmin; `.env.example` | `docker-compose.yml`, `infra/` |
| Contratos | OpenAPI e JSON Schema das filas | `contracts/` |
| **RF05** — treinamento | `POST /api/treinamentos` responde 202 e publica pelo outbox; o core consome `treinamento.status` | `src/main/java/.../treinamento/` |
| **RNF02** — tolerância a falhas | Outbox transacional reaproveitável por todos os módulos | `shared/outbox/` |
| **RF02** / **RNF01** — integração com o ML | `ClassificacaoClient` com timeout de 1,5 s, circuit breaker e fallback (Resilience4j), testado com WireMock | `src/main/java/.../classificacao/` |
| **RF04** / **RNF03** — agentes | Consentimento do colaborador, token JWT por tarefa com escopo, ferramenta de lembretes em `/ferramentas/**`, auditoria de toda chamada e 403 sem consentimento | `src/main/java/.../agente/` |

### William (Will) — Machine Learning e colaboradores

**Na documentação da arquitetura**
- README com o C4 completo (contexto, contêineres, componentes e código), diagramas dinâmicos e mensageria.
- Documentação do serviço de ML ([ml-service/README.md](ml-service/README.md)).

**Código desenvolvido**

| Requisito | O que foi feito | Onde |
|---|---|---|
| **RF02** — classificação | `ml-service` em FastAPI: `POST /classificacoes`, modelo versionado e recarga automática da versão nova | `ml-service/app/` |
| **RF05** — treinamento | `ml-worker`: consome `treinamento.solicitado`, com idempotência, retries com backoff e DLQ | `ml-service/app/` (worker) |
| **RNF01** — desempenho | Teste de carga com Locust: 300 usuários e p95 ≤ 2 s | `ml-service/loadtest/` |
| **RF01** — cadastro e consulta | Módulo `colaborador` (cadastro, listagem e consulta por id, e-mail único) e consulta de curso por id | `src/main/java/.../colaborador/`, `curso/internal/controller/CursoRestController` |

### Aliffer — documentos e front-end

**Na documentação da arquitetura**
- Módulo `documento` descrito no nível 3 (componentes) e como fonte do RAG.

**Código desenvolvido**

| Requisito | O que foi feito | Onde |
|---|---|---|
| **RF03** — base de documentos | Módulo `documento`: cadastro e consulta dos documentos institucionais (ementas, materiais) que o RAG usa, com o evento `DocumentoPublicadoEvent` | `src/main/java/.../documento/` |
| Front-end | Tema visual do front-end | `src/main/resources/static/css/style.css` |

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
| Home (entrar / criar conta) | http://localhost:8080/ |
| Painel (depois de entrar) | http://localhost:8080/painel.html |
| Swagger do core | http://localhost:8080/swagger-ui.html |
| ML pelo gateway | http://localhost:8080/ml/health |
| ML direto (usado pelo teste de carga) | http://localhost:8000/health e http://localhost:8000/docs |
| Painel do RabbitMQ | http://localhost:15672 (usuário `plataforma`, senha `plataforma`) |
| pgAdmin | http://localhost:5050 (`admin@example.com` / `admin`) |
| PostgreSQL | `localhost:5432`, banco `plataforma_db` (`plataforma` / `plataforma`) |

**Login:** na home, o colaborador cria a conta e entra com e-mail e senha. A API devolve um **JWT** (`POST /api/auth/login`), enviado como `Authorization: Bearer` em `/api/**`. O HTTP Basic (`admin` / `123456`) continua valendo para o Swagger.

Para parar, use `docker compose down`. Para apagar também os dados (volumes), use `docker compose down -v`.

> **pgAdmin:** para registrar o servidor, use o host `postgres` (o nome do serviço no compose, e não `localhost`), a porta `5432` e as credenciais do banco acima.

---

## 2. C4 — Nível 1: Contexto

Mostra quem usa a plataforma e com quais sistemas externos ela conversa.

```mermaid
flowchart TB
    colab(["<b>Colaborador</b><br/>[Pessoa]<br/>Faz a avaliação de competências<br/>e recebe recomendações de cursos"])
    rh(["<b>Gestor / RH</b><br/>[Pessoa]<br/>Cadastra cursos e documentos,<br/>pede treinamento do modelo<br/>e cria tarefas para os agentes"])

    plataforma["<b>SmartSea</b><br/>[Sistema]<br/>Cadastro, avaliação, classificação de nível (ML),<br/>recomendação de cursos (RAG) e agentes"]

    gemini["<b>Google Gemini</b><br/>[Sistema externo]<br/>LLM e embeddings"]
    agente["<b>Agente de IA</b><br/>[Sistema externo]<br/>Executa tarefas de orientação<br/>e acompanhamento"]

    colab -- "Usa<br/>[HTTP]" --> plataforma
    rh -- "Administra<br/>[HTTP]" --> plataforma
    plataforma -- "Gera recomendações e embeddings,<br/>julga a qualidade do RAG<br/>[HTTPS / API]" --> gemini
    plataforma -- "Envia tarefa com token<br/>de escopo restrito<br/>[AMQP]" --> agente
    agente -- "Age só pelas ferramentas do core<br/>[HTTP + Bearer token]" --> plataforma

    classDef pessoa fill:#08427b,stroke:#052e56,color:#fff
    classDef sistema fill:#1168bd,stroke:#0b4884,color:#fff
    classDef externo fill:#999999,stroke:#6b6b6b,color:#fff
    class colab,rh pessoa
    class plataforma sistema
    class gemini,agente externo
```

| Elemento | Papel |
|---|---|
| Colaborador | Responde a avaliação de competências e recebe a classificação de nível e as recomendações de cursos |
| Gestor / RH | Cadastra cursos e documentos institucionais, solicita o treinamento do modelo, registra consentimentos e cria tarefas para os agentes |
| Google Gemini | LLM usada para gerar as recomendações, os embeddings e também como juiz na avaliação do RAG. A chave fica só no `.env` ou nos *secrets* |
| Agente de IA | Recebe tarefas pela fila `tarefa.agente` e só pode agir chamando as ferramentas do core com um token de escopo restrito. Nunca acessa o banco. O consumidor dessa fila ainda está em definição pelo grupo (ver `contracts/README.md`) |

---

## 3. C4 — Nível 2: Contêineres

Reflete o [docker-compose.yml](docker-compose.yml). Cada caixa é um contêiner.

```mermaid
flowchart TB
    colab(["<b>Colaborador</b><br/>[Pessoa]"])
    rh(["<b>Gestor / RH</b><br/>[Pessoa]"])
    gemini["<b>Google Gemini</b><br/>[Sistema externo]"]
    agente["<b>Agente de IA</b><br/>[Sistema externo]"]

    subgraph plataforma["SmartSea — docker compose"]
        gateway["<b>API Gateway</b><br/>[Nginx 1.27]<br/>porta 8080 — entrada única<br/>roteia por caminho, limita o RAG"]
        core["<b>Core</b><br/>[Java 21, Spring Boot 3.5, Spring Modulith]<br/>regras de negócio, front-end estático,<br/>RAG, agentes, outbox"]
        mlapi["<b>ml-service</b><br/>[Python 3.12, FastAPI, scikit-learn]<br/>POST /classificacoes<br/>hot reload do modelo"]
        mlworker["<b>ml-worker</b><br/>[Python 3.12, pika]<br/>treina e versiona o modelo"]
        rageval["<b>rag-evaluation</b><br/>[Python 3.12, RAGAS]<br/>avalia a qualidade do RAG"]
        modelos[("<b>Repositório de modelos</b><br/>[Volume ml_modelos]<br/>v1, v2, ... + LATEST")]
        rabbit[["<b>RabbitMQ 3.13</b><br/>[Broker de mensagens]<br/>filas duráveis + DLQ"]]
        db[("<b>PostgreSQL 16 + pgvector</b><br/>[Banco de dados]<br/>dados de negócio + vetores do RAG")]
        pgadmin["<b>pgAdmin 4</b><br/>[Administração do banco]"]
    end

    colab -- "HTTP :8080" --> gateway
    rh -- "HTTP :8080" --> gateway
    agente -- "/ferramentas/** [HTTP + Bearer]" --> gateway
    gateway -- "/, /api/**, /ferramentas/**<br/>[HTTP]" --> core
    gateway -- "/ml/**<br/>[HTTP]" --> mlapi
    core -- "POST /classificacoes<br/>[REST, timeout 1,5 s, circuit breaker]" --> mlapi
    core -- "JPA / JDBC + pgvector" --> db
    core -- "publica e consome<br/>[AMQP, outbox]" --> rabbit
    core -- "chat + embeddings<br/>[HTTPS]" --> gemini
    rabbit -- "treinamento.solicitado" --> mlworker
    mlworker -- "treinamento.status" --> rabbit
    mlworker -- "grava versão nova" --> modelos
    mlapi -- "lê LATEST e carrega" --> modelos
    rabbit -- "avaliacao.solicitada" --> rageval
    rageval -- "avaliacao.status" --> rabbit
    rageval -- "juiz RAGAS<br/>[HTTPS]" --> gemini
    rabbit -- "tarefa.agente" --> agente
    pgadmin -- "PostgreSQL" --> db

    classDef pessoa fill:#08427b,stroke:#052e56,color:#fff
    classDef container fill:#438dd5,stroke:#2e6295,color:#fff
    classDef externo fill:#999999,stroke:#6b6b6b,color:#fff
    class colab,rh pessoa
    class gateway,core,mlapi,mlworker,rageval,modelos,rabbit,db,pgadmin container
    class gemini,agente externo
```

| Contêiner | Tecnologia | Responsabilidade |
|---|---|---|
| **gateway** | Nginx 1.27 ([gateway/nginx.conf](gateway/nginx.conf)) | Porta única de entrada (8080). Manda `/ml/**` para o ml-service e o resto para o core. Limita `/api/recomendacoes` a 5 req/s por cliente, para proteger a cota do Gemini. O core não publica porta: só é alcançado pelo gateway |
| **core** | Java 21, Spring Boot 3.5, Spring Modulith, Spring AI, Resilience4j | Monólito modular com as regras de negócio. Também serve o front-end estático (`src/main/resources/static`), faz o RAG (pgvector + Gemini), controla consentimento e auditoria dos agentes e publica mensagens pelo *transactional outbox* |
| **ml-service** | Python 3.12, FastAPI, scikit-learn ([ml-service/](ml-service/)) | `POST /classificacoes`: devolve nível, confiança e versão do modelo. Troca de modelo sem reiniciar (hot reload pelo arquivo `LATEST`) |
| **ml-worker** | Mesma imagem do ml-service, `python -m app.worker` | Consome `treinamento.solicitado`, treina, salva a nova versão e publica `treinamento.status`. É idempotente, faz 3 novas tentativas com backoff e manda para a DLQ depois disso. Aceita `--scale` |
| **rag-evaluation** | Python 3.12, RAGAS ([rag-evaluation/](rag-evaluation/)) | Consome `avaliacao.solicitada`, calcula as métricas do RAG (faithfulness, answer relevancy...) com o Gemini como juiz e publica `avaliacao.status` |
| **RabbitMQ** | RabbitMQ 3.13 com painel de administração | Filas duráveis, *ack* manual e Dead Letter Queue em todas as filas |
| **PostgreSQL** | PostgreSQL 16 com a extensão pgvector | Tabelas de negócio e, no schema `rag`, a tabela de vetores do RAG (índice HNSW, distância cosseno) |
| **pgAdmin** | pgAdmin 4 | Inspeção do banco em desenvolvimento |

Volumes: `postgres_data`, `rabbitmq_data`, `pgadmin_data`, `ml_modelos` (repositório de modelos, compartilhado entre ml-service e ml-worker) e `rag_avaliacoes` (resultados do RAGAS).

---

## 4. C4 — Nível 3: Componentes

### 4.1 Core (módulos do Spring Modulith)

Cada módulo é um pacote em `src/main/java/com/exemplo/usuario/`:
- o pacote base é a **API pública** do módulo;
- o subpacote `internal` é privado.

O Spring Modulith verifica essas fronteiras nos testes.

Nas setas do diagrama:
- linha cheia = chamada à API pública de outro módulo;
- linha tracejada = evento interno;
- linha grossa = integração externa.

```mermaid
flowchart TB
    gateway["<b>API Gateway</b><br/>[Nginx]"]
    mlapi["<b>ml-service</b>"]
    rabbit[["<b>RabbitMQ</b>"]]
    db[("<b>PostgreSQL + pgvector</b>")]
    gemini["<b>Google Gemini</b>"]

    subgraph core["Core — monólito modular"]
        shared["<b>shared</b><br/>Segurança (HTTP Basic), Swagger,<br/>erros globais, <b>Outbox</b>"]
        usuario["<b>usuario</b><br/>Cadastro de usuários"]
        colaborador["<b>colaborador</b><br/>Cadastro e consulta<br/>de colaboradores (RF01)"]
        curso["<b>curso</b><br/>Catálogo de cursos"]
        matricula["<b>matricula</b><br/>Matrícula e conclusão"]
        assinatura["<b>assinatura</b><br/>Plano e créditos"]
        mensalidade["<b>mensalidade</b><br/>Status da mensalidade"]
        documento["<b>documento</b><br/>Documentos institucionais<br/>(ementas, trilhas, políticas)"]
        recomendacao["<b>recomendacao</b><br/>RAG: indexação, busca,<br/>geração e avaliação"]
        classificacao["<b>classificacao</b><br/>Cliente do ML com timeout,<br/>circuit breaker e fallback"]
        treinamento["<b>treinamento</b><br/>Solicitação 202 + status<br/>do treino do modelo"]
        agente["<b>agente</b><br/>Consentimento, token por tarefa,<br/>ferramentas e auditoria"]
    end

    gateway --> shared
    matricula -- "UsuarioApi" --> usuario
    matricula -- "CursoService" --> curso
    matricula -- "AssinaturaService" --> assinatura
    usuario -- "AssinaturaService" --> assinatura
    mensalidade -- "UsuarioApi" --> usuario
    mensalidade -. "UsuarioCriadoEvent" .-> usuario
    documento -- "CursoService" --> curso
    recomendacao -- "CursoService, DocumentoService" --> documento
    recomendacao -. "CursoCriadoEvent" .-> curso
    recomendacao -. "DocumentoPublicadoEvent" .-> documento
    treinamento -- "Outbox" --> shared
    agente -- "Outbox" --> shared
    recomendacao -- "Outbox" --> shared

    classificacao == "POST /classificacoes" ==> mlapi
    shared == "OutboxPublisher [AMQP]" ==> rabbit
    rabbit == "treinamento.status" ==> treinamento
    rabbit == "avaliacao.status" ==> recomendacao
    recomendacao == "chat + embeddings" ==> gemini
    core == "JPA + pgvector" ==> db

    classDef modulo fill:#85bbf0,stroke:#5d82a8,color:#000
    classDef externo fill:#438dd5,stroke:#2e6295,color:#fff
    class shared,usuario,colaborador,curso,matricula,assinatura,mensalidade,documento,recomendacao,classificacao,treinamento,agente modulo
    class gateway,mlapi,rabbit,db,gemini externo
```

| Módulo | Responsabilidade | Endpoints principais |
|---|---|---|
| `shared` | Segurança, OpenAPI, tratamento global de erros e **Outbox** (`Outbox.registrar` dentro da transação; o `OutboxPublisher` publica depois do commit, com *publisher confirm*). Não depende de ninguém | `/home` |
| `usuario` | Perfil de aluno (plano, créditos, acesso). Nasce com o **mesmo id do colaborador** quando ele cria a conta (`ColaboradorCriadoEvent`). Publica `UsuarioCriadoEvent` | `GET /api/usuarios`, `GET /api/usuarios/{id}` |
| `colaborador` | Cadastro e consulta de colaboradores (RF01). Nome e e-mail são value objects, e o e-mail é único (repetido = 409). `ColaboradorService` é a API pública para os outros módulos | `GET/POST /api/colaboradores`, `GET /api/colaboradores/{id}` |
| `curso` | Catálogo de cursos (RF01). Publica `CursoCriadoEvent` | `GET/POST /api/cursos`, `GET /api/cursos/{id}` |
| `matricula` | Matrícula, conclusão e nota | `/api/matriculas/**` |
| `assinatura` / `mensalidade` | Plano, créditos e situação da mensalidade | `PUT /api/usuarios/{id}/mensalidade` |
| `documento` | Documentos institucionais que o RAG consulta. Publica `DocumentoPublicadoEvent` | `GET/POST/PUT /api/documentos` |
| `recomendacao` | Indexa cursos e documentos no pgvector (quando chegam os eventos), busca os trechos relevantes, gera a recomendação com o Gemini, valida a resposta e guarda o *trace* sem dados pessoais. Pede a avaliação RAGAS pela fila. Sem `LLM_API_KEY`, responde 503 (`RagDesligadoController`) | `POST /api/recomendacoes`, `/api/recomendacoes/traces`, `/api/recomendacoes/avaliacoes` |
| `classificacao` | `ClassificacaoClient`, a API pública usada pela avaliação. Chama o ml-service com timeout de 1,5 s e circuit breaker. Quando o ML falha, devolve `disponivel=false` em vez de lançar erro. Quando o ML responde 400, lança `ClassificacaoRecusadaException` | — (uso interno) |
| `treinamento` | Grava a solicitação, responde **202** e publica `treinamento.solicitado` pelo outbox. Consome `treinamento.status` de forma idempotente, ignorando status atrasado | `POST /api/treinamentos`, `GET /api/treinamentos/{id}` |
| `agente` | Consentimento do colaborador. Cria a tarefa e gera um JWT por tarefa, só com os escopos consentidos (válido por 2 h). Ferramentas para o agente, onde toda chamada confere escopo e consentimento e vai para a auditoria | `/api/consentimentos`, `POST /api/agentes/tarefas`, `GET /api/agentes/auditoria`, `POST /ferramentas/colaboradores/{id}/lembretes` |

> O módulo `avaliacao` (avaliação de competências, pessoa 1) ainda não está na `main`. Quando entrar, ele vai usar o `ColaboradorService` e o `ClassificacaoClient` acima.

### 4.2 ml-service

```mermaid
flowchart TB
    core["<b>Core</b><br/>(ClassificacaoClient)"]
    gateway["<b>API Gateway</b>"]
    rabbit[["<b>RabbitMQ</b>"]]
    modelos[("<b>Volume ml_modelos</b>")]

    subgraph api["ml-service (API)"]
        endpoint["<b>main.py</b><br/>[FastAPI]<br/>POST /classificacoes, GET /health<br/>erro 400 / 503 do contrato"]
        carregador["<b>CarregadorModelo</b><br/>[inferencia.py]<br/>hot reload pelo LATEST"]
        features["<b>features.py</b><br/>estatísticas das notas<br/>(não usa o colaboradorId)"]
    end

    subgraph worker["ml-worker"]
        rabbitpy["<b>rabbit.py</b><br/>[pika]<br/>prefetch 1, ack manual,<br/>publisher confirms"]
        processador["<b>ProcessadorTreinamento</b><br/>idempotência, novas tentativas, DLQ"]
        processados[("<b>RegistroProcessados</b><br/>[SQLite]<br/>ids já processados")]
        treino["<b>treino.py</b><br/>StandardScaler + LogisticRegression"]
    end

    repo["<b>RepositorioModelos</b><br/>[repositorio.py]<br/>versões v1, v2... + troca atômica do LATEST"]

    core -- "REST" --> endpoint
    gateway -- "/ml/**" --> endpoint
    endpoint --> carregador
    endpoint --> features
    carregador --> repo
    rabbit -- "treinamento.solicitado" --> rabbitpy
    rabbitpy --> processador
    processador --> processados
    processador --> treino
    treino --> repo
    processador -- "treinamento.status<br/>ou retry.N" --> rabbit
    repo --> modelos

    classDef comp fill:#85bbf0,stroke:#5d82a8,color:#000
    classDef externo fill:#438dd5,stroke:#2e6295,color:#fff
    class endpoint,carregador,features,rabbitpy,processador,processados,treino,repo comp
    class core,gateway,rabbit,modelos externo
```

Mais detalhes, incluindo a topologia das filas e o teste de carga, estão em [ml-service/README.md](ml-service/README.md).

### 4.3 rag-evaluation

| Componente | Responsabilidade |
|---|---|
| `worker/rabbit.py` e `worker/processador.py` | Consome `avaliacao.solicitada`. É idempotente e, em caso de 429, 5xx ou timeout do Gemini, faz até 3 novas tentativas com backoff de 30, 60 e 120 s. Depois disso, manda para a DLQ |
| `app.py` | Calcula as métricas RAGAS. `faithfulness` e `answer_relevancy` rodam sempre; `context_precision` e `context_recall` só rodam quando há resposta de referência |
| Volume `rag_avaliacoes` | Guarda os resultados das avaliações |

Ele usa como juiz um modelo diferente do que gera as respostas (`RAGAS_JUDGE_MODEL`), para o Gemini não julgar a si mesmo.

---

## 5. C4 — Nível 4: Código

### 5.1 Classificação de nível (core → ml-service)

```mermaid
classDiagram
    direction LR
    class ClassificacaoClient {
        <<interface>>
        +classificar(colaboradorId, respostas) ResultadoClassificacao
    }
    class MlClassificacaoHttpClient {
        -RestClient http
        -CircuitBreaker circuitBreaker
        +classificar(colaboradorId, respostas) ResultadoClassificacao
        -chamarMl() ResultadoClassificacao
        -fallback(motivo) ResultadoClassificacao
    }
    class ResultadoClassificacao {
        <<record>>
        +boolean disponivel
        +String nivel
        +Double confianca
        +String modeloVersao
        +String motivo
    }
    class RespostaAvaliacao {
        <<record>>
        +String competencia
        +int valor
    }
    class ClassificacaoRecusadaException
    class CarregadorModelo {
        <<ml-service>>
        +atualizar()
        +obter() tuple~modelo, versao~
        +versao_em_uso() str
    }
    class RepositorioModelos {
        <<ml-service>>
        +salvar(modelo, metadados) str
        +carregar(versao) tuple
        +versao_atual() str
    }
    ClassificacaoClient <|.. MlClassificacaoHttpClient
    MlClassificacaoHttpClient ..> RespostaAvaliacao
    MlClassificacaoHttpClient ..> ResultadoClassificacao
    MlClassificacaoHttpClient ..> ClassificacaoRecusadaException : ML respondeu 400
    MlClassificacaoHttpClient ..> CarregadorModelo : POST /classificacoes
    CarregadorModelo --> RepositorioModelos
```

### 5.2 Treinamento assíncrono do modelo (core → RabbitMQ → ml-worker)

```mermaid
classDiagram
    direction LR
    class SolicitacaoTreinamentoService {
        +solicitar(datasetRef) SolicitacaoTreinamentoResponseDTO
        +buscar(id) SolicitacaoTreinamentoResponseDTO
    }
    class Outbox {
        +registrar(id, fila, mensagem)
    }
    class OutboxPublisher {
        +enviarPendentes()
    }
    class TreinamentoStatusListener {
        +receber(mensagem)
    }
    class StatusTreinamento {
        <<enum>>
        PENDENTE
        EM_EXECUCAO
        CONCLUIDO
        FALHOU
        +podeIrPara(novo) boolean
    }
    class ProcessadorTreinamento {
        <<ml-worker>>
        +processar(corpo, tentativa) Acao
    }
    class RegistroProcessados {
        <<ml-worker>>
        +ja_processado(id) bool
        +marcar(id, resultado)
    }
    class PublicadorRabbit {
        <<ml-worker>>
        +publicar_status(mensagem)
        +reenfileirar(corpo, tentativa)
    }
    class RepositorioModelos {
        <<ml-worker>>
        +salvar(modelo, metadados) str
    }
    SolicitacaoTreinamentoService --> Outbox : mesma transação
    OutboxPublisher ..> ProcessadorTreinamento : treinamento.solicitado
    ProcessadorTreinamento --> RegistroProcessados : idempotência
    ProcessadorTreinamento --> RepositorioModelos : nova versão
    ProcessadorTreinamento --> PublicadorRabbit
    PublicadorRabbit ..> TreinamentoStatusListener : treinamento.status
    TreinamentoStatusListener --> StatusTreinamento : ignora status atrasado
```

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
| **RF01** — cadastro e consulta de colaboradores e cursos | Módulos `colaborador` (`/api/colaboradores`) e `curso` (`/api/cursos`): cadastro (201), listagem e consulta por id (404 se não existe) |
| **RF02** — classificação do nível | `ClassificacaoClient` (core) → `POST /classificacoes` (ml-service, regressão logística do scikit-learn) |
| **RF03** — recomendação de cursos | Módulo `recomendacao`: RAG com pgvector + Gemini, com fontes citadas, e avaliação offline com RAGAS (`rag-evaluation`) |
| **RF04** — agentes | Módulo `agente`: tarefas com token por tarefa e ferramentas em `/ferramentas/**` |
| **RF05** — treinamento do modelo | `POST /api/treinamentos` (202 + outbox) → `ml-worker` → nova versão usada sem reiniciar a API |
| **RNF01** — 95% das classificações em até 2 s com 300 usuários | ml-service leve (inferência em memória, 2 processos uvicorn) + teste de carga com Locust em [ml-service/loadtest/](ml-service/loadtest/) |
| **RNF02** — tolerância a falhas | Outbox, filas duráveis, *ack* manual, idempotência por `id`, novas tentativas com backoff, DLQ e circuit breaker com fallback no `ClassificacaoClient`. Um treino pedido com o ML desligado fica na fila e é concluído quando o worker volta |
| **RNF03** — segurança e privacidade | Agente só age por ferramentas, com escopo do token, consentimento (revogado = 403) e auditoria de toda chamada. Dados pessoais não vão para o Gemini (o trace guarda só nível e competências), e o modelo de ML não usa o `colaboradorId`. A chave da LLM fica fora do git |

---

## 9. Requisitos arquiteturalmente significativos (ASRs)

| ASR | Requisito | Decisão de arquitetura | Evidência |
|---|---|---|---|
| **ASR-1** — Disponibilidade | RNF02: aceitar treinamento com o ML fora do ar | Treinamento assíncrono: outbox + RabbitMQ (fila durável, retry, DLQ). O core responde `202` e o `ml-worker` processa quando voltar | `TreinamentoComMlDesligadoIntegracaoTest` |
| **ASR-2** — Desempenho | RNF01: 95% das classificações em até 2 s com 300 usuários | Classificação num serviço próprio e stateless (`ml-service`), separado do treino; o core chama com timeout e circuit breaker | Locust em [ml-service/loadtest/](ml-service/loadtest/) |
| **ASR-3** — Segurança | RNF03: proteger dados pessoais e controlar os agentes | Agente só age por ferramentas, com token por tarefa e consentimento (revogado = 403) e auditoria; o RAG não manda dados pessoais ao LLM; só o gateway fica exposto | `AgenteIntegracaoTest` |

---

## 10. Registro de decisão (ADR)

[**ADR-002 — Monólito modular híbrido com serviços de IA independentes**](docs/adr/ADR-002-monolito-modular-hibrido.md): por que o negócio ficou num core modular e a IA em serviços Python, e quando usar REST ou RabbitMQ. O [ADR-001](docs/adr/ADR-001-monolito-modular.md) é da etapa anterior e explica a divisão do core em módulos.

---

## 11. Estrutura do repositório

```
├── src/                   Core (Spring Boot): módulos em src/main/java/com/exemplo/usuario/
│   └── main/resources/static/   front-end (index.html = home com login, painel.html, recomendacoes.html, avaliacao-rag.html)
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

## 12. Testes

| Parte | Comando | O que cobre |
|---|---|---|
| Core | `mvn test` | Unidade, API com MockMvc + H2 (sem RabbitMQ no perfil H2), WireMock para o ML, verificação dos módulos com Spring Modulith, 403 do agente sem consentimento |
| ml-service | `cd ml-service && pytest` | API, modelo, hot reload, worker e idempotência. Os testes de RabbitMQ rodam contra o broker do compose e são pulados se ele não estiver no ar |
| rag-evaluation | `cd rag-evaluation && pytest` | Worker da fila e cálculo das métricas |
| RNF01 | `cd ml-service/loadtest && locust --config rnf01.conf` | 300 usuários e p95 ≤ 2 s. O processo sai com código 1 se não atender |

---

## 13. Documentação complementar

- [ml-service/README.md](ml-service/README.md): serviço de ML em detalhe (modelo, hot reload, topologia das filas, teste de carga).
- [contracts/README.md](contracts/README.md): contratos e fluxo dos agentes.
- [docs/adr/ADR-002-monolito-modular-hibrido.md](docs/adr/ADR-002-monolito-modular-hibrido.md): decisão pela arquitetura híbrida (esta AF).
- [docs/adr/ADR-001-monolito-modular.md](docs/adr/ADR-001-monolito-modular.md): decisão pelo monólito modular.
- [README-ARQUITETURA.md](README-ARQUITETURA.md) e [README-ESTUDO-CAMADAS.md](README-ESTUDO-CAMADAS.md): histórico da etapa anterior (refatoração do monólito em camadas para monólito modular).
