# ml-service

Serviço de ML da Plataforma de Formação Inteligente (pessoa 3).

- `POST /classificacoes`: classifica o nível do colaborador (contrato em `contracts/ml-api.yaml`).
- Worker que consome `treinamento.solicitado` e publica `treinamento.status`.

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

## Variáveis de ambiente

| Variável | Padrão | Uso |
|---|---|---|
| `MODELOS_DIR` | `./modelos` | Repositório de modelos (compartilhado entre API e worker) |
| `DATASETS_DIR` | `.` | Pasta base onde o `datasetRef` das mensagens é resolvido |
| `DATASET_INICIAL` | `datasets/avaliacoes.csv` | Dataset da primeira versão do modelo |
| `RABBITMQ_HOST` / `RABBITMQ_PORT` | `localhost` / `5672` | Conexão com o RabbitMQ |
| `RABBITMQ_USER` / `RABBITMQ_PASSWORD` | `guest` / `guest` | Credenciais (no compose vêm do `.env`) |
| `MAX_TENTATIVAS` | `3` | Novas tentativas antes da DLQ |
| `BACKOFF_BASE_SEGUNDOS` | `2` | Espera da tentativa *n* = base × 2^(n-1) |
