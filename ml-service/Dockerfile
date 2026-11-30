FROM python:3.12-slim

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    PIP_NO_CACHE_DIR=1 \
    PIP_DISABLE_PIP_VERSION_CHECK=1 \
    MODELOS_DIR=/data/modelos \
    DATASETS_DIR=/app \
    WEB_CONCURRENCY=2

WORKDIR /app

RUN useradd --create-home --uid 1000 ml \
    && mkdir -p /data/modelos \
    && chown -R ml:ml /data

COPY requirements.txt .
RUN pip install -r requirements.txt

COPY app ./app
COPY datasets ./datasets

USER ml

# A imagem ja sai com a v1 treinada. Um volume vazio montado em /data/modelos
# recebe esse conteudo na primeira vez, entao a API nao precisa treinar ao subir
# (e os processos do uvicorn nao disputam quem cria a v1).
RUN python -m app.modelo.treino

VOLUME /data/modelos
EXPOSE 8000

# API por padrao; o worker usa a mesma imagem com: python -m app.worker
# o uvicorn le o numero de processos de WEB_CONCURRENCY
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000"]
