# ml-service

Serviço de ML da Plataforma de Formação Inteligente (pessoa 3).

- `POST /classificacoes`: classifica o nível do colaborador (contrato em `contracts/ml-api.yaml`).
- Worker que consome `treinamento.solicitado` e publica `treinamento.status`.

## Requisitos atendidos

| Requisito | Onde |
|---|---|
| RF02: classificação do nível | `POST /classificacoes` ([app/main.py](app/main.py)) com modelo scikit-learn ([app/modelo/](app/modelo/)) |
| RF05: treinamento assíncrono (lado do ML) | Worker ([app/worker/](app/worker/)): treina, versiona e publica `EM_EXECUCAO` → `CONCLUIDO` / `FALHOU` |
| RF05: nova versão sem reiniciar | Hot reload pelo `modelos/LATEST` ([app/modelo/inferencia.py](app/modelo/inferencia.py)) |
| RNF01: 95% em até 2 s com 300 usuários | Teste de carga com Locust ([loadtest/](loadtest/)) |
| RNF02: tolerância a falhas | Filas duráveis, *ack* manual, idempotência por `id`, 3 novas tentativas com backoff, DLQ e reconexão automática |

## Rodar localmente

Requer Python 3.12.

```bash
cd ml-service
python -m venv .venv
# Windows: .venv\Scripts\activate    | Linux/macOS: source .venv/bin/activate
pip install -r requirements-dev.txt

pytest                                   # testes
uvicorn app.main:app --reload --port 8000
```

## API

```bash
curl -X POST http://localhost:8000/classificacoes -H "Content-Type: application/json" \
  -d '{"colaboradorId":42,"respostas":[{"competencia":"java","valor":4},{"competencia":"sql","valor":2}]}'
# {"nivel":"INTERMEDIARIO","confianca":0.87,"modeloVersao":"v1"}
```

| Status | Quando |
|---|---|
| 200 | `{ nivel, confianca, modeloVersao }` |
| 400 | Corpo inválido (`{ "erro": "..." }`) |
| 503 | Ainda não há modelo no repositório |

`GET /health` devolve `{ "status": "UP", "modeloVersao": ... }`. A versão é a que a próxima classificação vai usar, porque o `/health` também confere o `LATEST`. Documentação interativa em `/docs`.

**Hot reload:** a cada requisição, a API faz um `stat` no `modelos/LATEST`. Quando o worker publica uma versão nova, ela é carregada na hora, sem reiniciar. Requisições que já estão em andamento terminam com o modelo antigo. Se a versão nova estiver corrompida, a API registra o erro e continua com a anterior.

## Modelo

- **Features** ([app/modelo/features.py](app/modelo/features.py)): as competências mudam de uma avaliação para outra, então o modelo não usa o nome da competência. Ele usa estatísticas das notas: média, mínimo, máximo, desvio, fração de notas ≥ 4, fração ≤ 1 e quantidade de respostas.
- **Algoritmo:** `StandardScaler` + `LogisticRegression` do scikit-learn. O `predict_proba` dá a `confianca`.
- **Dataset de exemplo** ([datasets/avaliacoes.csv](datasets/avaliacoes.csv)): 600 avaliações sintéticas, cerca de 200 por nível. Cada linha tem a coluna `nivel` e uma coluna por competência, com notas de 0 a 5. Célula vazia significa que a competência não foi avaliada.

### Repositório de modelos

```
modelos/
  v1/modelo.joblib  v1/metadados.json
  v2/...
  LATEST             ← versão em uso
```

Cada versão é gravada por completo antes de o `LATEST` ser trocado, de forma atômica (`os.replace`). Assim, quem lê o repositório nunca pega um modelo pela metade. Quando o repositório está vazio, a primeira versão é treinada com o `DATASET_INICIAL`.

Para treinar uma versão nova manualmente:

```bash
python -m app.modelo.treino --dataset datasets/avaliacoes.csv
```

## Worker de treinamento

```bash
python -m app.worker
```

Ele consome `treinamento.solicitado`, treina o modelo com o dataset indicado em `datasetRef` (relativo a `DATASETS_DIR`), salva a nova versão no repositório e publica em `treinamento.status`: `EM_EXECUCAO` → `CONCLUIDO` (com `modeloVersao`) ou `FALHOU` (com `erro`). A API passa a usar a versão nova sozinha, pelo hot reload.

- **Idempotência:** os `id` já processados ficam em `modelos/processados.sqlite3`. Uma mensagem repetida recebe *ack* e é ignorada, mesmo depois de o worker reiniciar.
- **Novas tentativas:** se o treino falha, a mensagem vai para `treinamento.solicitado.retry.N` com o header `x-tentativas`. O TTL dessa fila (2 s, 4 s, 8 s) faz a mensagem voltar para a fila principal. Depois de `MAX_TENTATIVAS`, o worker publica `FALHOU` e dá *nack* sem requeue, e a mensagem vai para a DLQ.
- **Mensagem fora do contrato:** vai direto para a DLQ, sem novas tentativas.
- **Concorrência:** `prefetch=1`, um treino por vez em cada worker. Para ter mais vazão, suba mais réplicas: `docker compose up --build --scale ml-worker=3`. Todas as réplicas compartilham o mesmo repositório de modelos e o mesmo registro de idempotência.
- **ML fora do ar (RNF02):** as filas são duráveis e o *ack* é manual. Uma solicitação feita com o worker desligado fica esperando na fila, e o worker se reconecta sozinho quando o RabbitMQ volta.

### Topologia (igual no core e no ML)

Todas as mensagens passam pela exchange padrão (`""`), com a routing key igual ao nome da fila. O core declara `treinamento.solicitado`, `treinamento.status` e as DLQs dessas duas filas com os mesmos argumentos, em `src/main/java/com/exemplo/usuario/treinamento/internal/mensageria/FilasTreinamento.java`. Assim, um pedido feito antes de o worker subir pela primeira vez já fica guardado.

**Se mudar algum argumento aqui em [app/worker/topologia.py](app/worker/topologia.py), avise a pessoa 2 para mudar lá também.** Se os argumentos ficarem diferentes, quem declarar a fila por último recebe `PRECONDITION_FAILED`.

| Fila | Argumentos |
|---|---|
| `treinamento.solicitado` | `x-dead-letter-exchange=""`, `x-dead-letter-routing-key=treinamento.solicitado.dlq` |
| `treinamento.status` | `x-dead-letter-exchange=""`, `x-dead-letter-routing-key=treinamento.status.dlq` |
| `treinamento.solicitado.dlq`, `treinamento.status.dlq` | nenhum |
| `treinamento.solicitado.retry.{1,2,3}` | `x-message-ttl` = 2000/4000/8000, dead-letter de volta para `treinamento.solicitado` (filas internas do ML) |

Todas as filas são `durable`, e as mensagens são publicadas como persistentes.

## Testes

```bash
pytest                    # tudo; os de RabbitMQ são pulados se ele não estiver no ar
pytest -m "not rabbitmq"  # só os testes de unidade
```

Os testes de integração (`tests/test_worker_rabbitmq.py`) usam o RabbitMQ do compose (`docker compose up -d rabbitmq` na raiz). As credenciais vêm das variáveis de ambiente, depois do `.env` da raiz (opcional) e, por fim, dos mesmos padrões do compose (`plataforma`/`plataforma`). As mensagens de exemplo saem dos `examples` de `contracts/mensagens/*.schema.json`, e os status publicados são validados contra o schema. Cada teste usa filas com um prefixo único e apaga essas filas no final.

## Teste de carga (RNF01)

O [loadtest/locustfile.py](loadtest/locustfile.py) simula colaboradores mandando avaliações aleatórias, de 2 a 8 competências cada, para o `POST /classificacoes`. As configurações do RNF01 estão em [loadtest/rnf01.conf](loadtest/rnf01.conf): 300 usuários, 30 novos por segundo até chegar lá, 2 minutos de execução e cerca de 1 requisição por segundo por usuário.

```bash
# com a API no ar (docker compose ou uvicorn)
cd ml-service/loadtest
locust --config rnf01.conf                                   # contra http://localhost:8000
locust --config rnf01.conf --host http://outro-host:8000     # outro endereço
```

No fim, aparece `RNF01 ATENDIDO` ou `RNF01 NAO ATENDIDO`, com o p95 e a taxa de falhas. O processo sai com **código 1** se o p95 passar de 2000 ms ou se mais de 1% das requisições falharem. Os limites podem ser mudados por `RNF01_P95_MS` e `RNF01_MAX_FALHAS`.

O relatório também mostra, só como informação, a fração de respostas acima de **1,5 s**. Esse é o timeout do `ClassificacaoClient` do core (`plataforma.ml.timeout`). Acima dele, o core desiste, devolve `disponivel=false` e conta uma falha para o circuit breaker, que abre com 50% de falhas. Ou seja, mesmo com o RNF01 atendido, essa fração precisa ficar perto de zero. Para comparar com outro valor, use `TIMEOUT_CORE_MS`. O relatório fica em `loadtest/resultado-rnf01.html`, e os CSVs em `resultado-rnf01_*.csv`.

Para ver os gráficos em tempo real, rode `locust -f locustfile.py --host http://localhost:8000` (sem o `--config`) e abra http://localhost:8089.

> Dica: o Locust e a API disputam a CPU quando rodam na mesma máquina. Se o p95 ficar alto, aumente `ML_WEB_CONCURRENCY` (processos do uvicorn) no compose ou rode o Locust em outra máquina.

## Docker

A mesma imagem ([Dockerfile](Dockerfile)) serve para a API (comando padrão) e para o worker (`python -m app.worker`). A imagem já sai com a **v1 treinada**. Um volume vazio montado em `/data/modelos` recebe essa v1 na primeira vez que sobe.

Os serviços ficam no `docker-compose.yml` da raiz e sobem junto com o resto da aplicação. Não precisa de `.env`. Na raiz do repositório:

```bash
docker compose up --build
curl http://localhost:8000/health          # direto no ml-service
curl http://localhost:8080/ml/health       # pelo API Gateway
```

Pelo gateway (porta 8080), o ML fica em `/ml/**`: por exemplo, `POST http://localhost:8080/ml/classificacoes`. A porta 8000 continua publicada para o teste de carga medir o ml-service direto.

| Serviço | O que é |
|---|---|
| `ml-service` | API na porta `8000` (`ML_SERVICE_PORT`), com `WEB_CONCURRENCY` processos do uvicorn (padrão 2) |
| `ml-worker` | Consumidor de `treinamento.solicitado`. Usa a imagem construída pelo `ml-service`, depende do RabbitMQ estar saudável e aceita `--scale` |
| volume `ml_modelos` | Repositório de modelos compartilhado: o worker grava, a API lê |

### Demonstração do RNF02 (ML desligado)

Com tudo no ar (`docker compose up --build`, em outro terminal). O `/api/**` do core pede login. Use o usuário configurado no core no lugar de `<usuario>:<senha>`; em desenvolvimento, é `admin:123456`.

```bash
docker compose stop ml-worker

curl -i -u <usuario>:<senha> -X POST http://localhost:8080/api/treinamentos \
  -H "Content-Type: application/json" -d '{"datasetRef":"datasets/avaliacoes.csv"}'
# -> 202 Accepted; o Location aponta para /api/treinamentos/{id}
curl -u <usuario>:<senha> http://localhost:8080/api/treinamentos/{id}
# -> status PENDENTE; a mensagem fica parada na fila treinamento.solicitado
#    (dá para ver no painel do RabbitMQ: http://localhost:15672)

docker compose start ml-worker
curl -u <usuario>:<senha> http://localhost:8080/api/treinamentos/{id}
# -> status CONCLUIDO, com a modeloVersao nova
curl http://localhost:8000/health
# -> a API do ML já mostra a versão nova, sem reiniciar
```

## Variáveis de ambiente

| Variável | Padrão | Uso |
|---|---|---|
| `MODELOS_DIR` | `./modelos` | Repositório de modelos (compartilhado entre API e worker) |
| `DATASETS_DIR` | `.` | Pasta base onde o `datasetRef` das mensagens é resolvido |
| `DATASET_INICIAL` | `datasets/avaliacoes.csv` | Dataset da primeira versão do modelo |
| `TREINAR_MODELO_INICIAL` | `true` | A API treina a v1 ao subir se o repositório estiver vazio |
| `RABBITMQ_HOST` / `RABBITMQ_PORT` | `localhost` / `5672` | Conexão com o RabbitMQ |
| `RABBITMQ_USER` / `RABBITMQ_PASSWORD` | `guest` / `guest` | Credenciais (no compose vêm do `.env`) |
| `MAX_TENTATIVAS` | `3` | Novas tentativas antes da DLQ |
| `BACKOFF_BASE_SEGUNDOS` | `2` | Espera da tentativa *n* = base × 2^(n-1) |
| `WEB_CONCURRENCY` | `2` (na imagem) | Processos do uvicorn da API |

No Docker, `MODELOS_DIR=/data/modelos` e `DATASETS_DIR=/app`, então o `datasetRef` `datasets/avaliacoes.csv` aponta para `/app/datasets/avaliacoes.csv`.
