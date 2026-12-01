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

COPY app.py .

USER avaliacao

# resultados das avaliacoes (um JSON por job)
VOLUME /data
EXPOSE 8000

# um processo so: o job roda numa thread do proprio processo
CMD ["uvicorn", "app:app", "--host", "0.0.0.0", "--port", "8000"]
