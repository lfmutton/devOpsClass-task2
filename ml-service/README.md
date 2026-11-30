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
