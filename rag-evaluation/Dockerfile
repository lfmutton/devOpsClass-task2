FROM python:3.12-slim

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    PIP_NO_CACHE_DIR=1 \
    PIP_DISABLE_PIP_VERSION_CHECK=1 \
    DATA_DIR=/data

WORKDIR /app

RUN useradd --create-home --uid 1000 avaliacao \
    && mkdir -p /data/experiments \
    && chown -R avaliacao:avaliacao /data

COPY requirements.txt .
RUN pip install -r requirements.txt

# app.py tem o avaliar() (RAGAS + Gemini); worker/ consome a fila avaliacao.solicitada
COPY app.py .
COPY worker ./worker

USER avaliacao

# ids das mensagens ja processadas (idempotencia)
VOLUME /data

# worker da fila: uma avaliacao por vez, com retry e DLQ (padrao do ml-worker)
CMD ["python", "-m", "worker"]
