"""Servico de avaliacao offline do RAG (RF03) com RAGAS, usando o Gemini como juiz.

Baseado no servico de avaliacao do gamification. O core manda um trace
(pergunta, contextos recuperados e resposta), o servico devolve um id na hora
e calcula as notas numa thread. O resultado fica num JSON em DATA_DIR.

Nao inventa metricas: context_precision e context_recall so rodam quando
vem uma resposta de referencia (ground truth).
"""
import json
import math
import os
import threading
import uuid
from contextlib import asynccontextmanager
from datetime import datetime, timezone
from pathlib import Path
from typing import List

from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field

METRICAS_SEM_REFERENCIA = ["faithfulness", "answer_relevancy"]
METRICAS_COM_REFERENCIA = ["context_precision", "context_recall"]

# Limites para o job nao ficar "running" para sempre (ex.: cota do Gemini esgotada, 429).
# Estourou? O job vira "failed" com o erro, e o core mostra isso.
TENTATIVAS = int(os.getenv("RAGAS_MAX_RETRIES", "2"))
TIMEOUT_SEGUNDOS = int(os.getenv("RAGAS_TIMEOUT_SECONDS", "60"))

STORE = Path(os.getenv("DATA_DIR", str(Path(__file__).resolve().parent / "data"))) / "experiments"
STORE.mkdir(parents=True, exist_ok=True)
lock = threading.Lock()


def marcar_interrompidos():
    """Na subida nenhuma thread esta rodando: job ainda "running" e sobra de um restart
    (o container caiu no meio da avaliacao). Sem isso ele ficaria "running" para sempre."""
    for caminho in STORE.glob("*.json"):
        job = json.loads(caminho.read_text(encoding="utf-8"))
        if job.get("status") == "running":
            job.update(status="failed", error="Interrompida: o servico reiniciou durante a avaliacao",
                       finished_at=agora())
            salvar(job)


@asynccontextmanager
async def ciclo_de_vida(_app):
    marcar_interrompidos()
    yield


app = FastAPI(title="Plataforma de Formacao - Avaliacao RAGAS", version="1.0", lifespan=ciclo_de_vida)


class EvaluateRequest(BaseModel):
    trace_id: int
    question: str = Field(min_length=1)
    answer: str = Field(min_length=1)
    contexts: List[str] = Field(min_length=1)
    reference: str = ""


def agora():
    return datetime.now(timezone.utc).isoformat()


def metricas_pedidas(req: EvaluateRequest) -> List[str]:
    if req.reference.strip():
        return METRICAS_SEM_REFERENCIA + METRICAS_COM_REFERENCIA
    return list(METRICAS_SEM_REFERENCIA)


def salvar(job):
    """Escrita atomica: grava num .tmp e troca, para nunca ler um JSON pela metade."""
    with lock:
        destino = STORE / (job["id"] + ".json")
        tmp = destino.with_suffix(".tmp")
        tmp.write_text(json.dumps(job, ensure_ascii=False, indent=2), encoding="utf-8")
        tmp.replace(destino)


def ler(job_id):
    try:
        uuid.UUID(job_id)
    except ValueError:
        raise HTTPException(400, "ID invalido")
    caminho = STORE / (job_id + ".json")
    if not caminho.exists():
        raise HTTPException(404, "Avaliacao nao encontrada")
    return json.loads(caminho.read_text(encoding="utf-8"))


def nota(valor):
    """O RAGAS devolve NaN quando nao consegue calcular; no JSON isso vira null."""
    if valor is None or math.isnan(float(valor)):
        return None
    return float(valor)


def avaliar(req: EvaluateRequest) -> dict:
    """Chama o RAGAS com o Gemini como juiz. Os testes trocam esta funcao por um falso."""
    # imports aqui dentro: o servico sobe rapido e os testes nao carregam o RAGAS
    from datasets import Dataset
    from langchain_google_genai import ChatGoogleGenerativeAI, GoogleGenerativeAIEmbeddings
    from ragas import evaluate
    from ragas.embeddings import LangchainEmbeddingsWrapper
    from ragas.llms import LangchainLLMWrapper
    from ragas.metrics import answer_relevancy, context_precision, context_recall, faithfulness
    from ragas.run_config import RunConfig

    chave = os.getenv("LLM_API_KEY")
    if not chave:
        raise RuntimeError("LLM_API_KEY ausente")

    metricas = [faithfulness, answer_relevancy]
    registro = {"question": req.question, "answer": req.answer, "contexts": req.contexts}
    if req.reference.strip():
        registro["ground_truth"] = req.reference.strip()
        metricas += [context_precision, context_recall]

    juiz = ChatGoogleGenerativeAI(
        model=os.getenv("RAGAS_JUDGE_MODEL", os.getenv("LLM_MODEL", "gemini-3.5-flash-lite")),
        google_api_key=chave,
        temperature=0,
        max_retries=TENTATIVAS,
        timeout=TIMEOUT_SEGUNDOS,
    )
    embeddings = GoogleGenerativeAIEmbeddings(
        model="models/" + os.getenv("EMBEDDING_MODEL", "gemini-embedding-001"),
        google_api_key=chave,
    )
    resultado = evaluate(
        dataset=Dataset.from_list([registro]),
        metrics=metricas,
        llm=LangchainLLMWrapper(juiz),
        embeddings=LangchainEmbeddingsWrapper(embeddings),
        run_config=RunConfig(timeout=TIMEOUT_SEGUNDOS, max_retries=TENTATIVAS, max_wait=10),
        raise_exceptions=True,
    )
    notas = resultado.to_pandas().iloc[0].to_dict()
    return {m.name: nota(notas.get(m.name)) for m in metricas}


def executar(job, req: EvaluateRequest):
    try:
        job.update(status="completed", scores=avaliar(req))
    except Exception as exc:
        # so a primeira linha: o 429 do Google traz um dump enorme
        resumo = str(exc).strip().splitlines()[0][:300] if str(exc).strip() else ""
        job.update(status="failed", error=f"{type(exc).__name__}: {resumo}")
    finally:
        job["finished_at"] = agora()
        salvar(job)


@app.get("/health")
def health():
    return {"status": "ok"}


@app.post("/experiments/run", status_code=202)
def run(req: EvaluateRequest):
    job = {
        "id": str(uuid.uuid4()),
        "trace_id": req.trace_id,
        "status": "running",
        "created_at": agora(),
        "metrics_requested": metricas_pedidas(req),
        "reference_supplied": bool(req.reference.strip()),
    }
    salvar(job)
    threading.Thread(target=executar, args=(dict(job), req), daemon=True).start()
    return {"id": job["id"], "status": job["status"]}


@app.get("/experiments/{job_id}")
def get(job_id: str):
    return ler(job_id)


@app.get("/experiments")
def listar():
    jobs = [json.loads(p.read_text(encoding="utf-8")) for p in STORE.glob("*.json")]
    return sorted(jobs, key=lambda j: j["created_at"], reverse=True)[:50]
