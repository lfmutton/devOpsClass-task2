"""Avalia o RAG com o conjunto fixo de seed/avaliacao-rag.json.

Para cada pedido: pede a recomendacao ao core e mede
- acerto_1: o 1o curso recomendado esta entre os esperados (ou, sem esperados, nao recomendou nada);
- acerto_qualquer: algum curso recomendado esta entre os esperados;
- recall_busca: fracao dos esperados que a busca no pgvector trouxe (parte R do RAG, sem gastar cota);
- com --ragas: faithfulness e answer_relevancy do trace (parte G do RAG, gasta cota do Gemini).

So biblioteca padrao. Uso, na raiz do repositorio, com o core no ar:
  python rag-evaluation/avaliar_catalogo.py
  python rag-evaluation/avaliar_catalogo.py --ragas
A senha vem de CORE_ADMIN_PASSWORD; sem ela, o script pede na hora. Nunca fica no arquivo.
"""
import argparse
import base64
import getpass
import json
import os
import re
import time
import urllib.request
from datetime import datetime
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
TITULO_CURSO = re.compile(r"^Curso: (.+?)\. Conteudo:")


# ---------- metricas (funcoes puras, testadas em tests/test_avaliar_catalogo.py) ----------

def consulta(pedido):
    """A mesma pergunta que o core grava no trace (PromptRecomendacao.consulta)."""
    return f"Nivel {pedido['nivel']}. Competencias: {', '.join(pedido['competencias'])}"


def titulos_recuperados(contextos):
    """Cursos que a busca trouxe, lidos dos contextos do trace (os documentos sao ignorados)."""
    return [m.group(1) for c in contextos if (m := TITULO_CURSO.match(c))]


def metricas(esperados, recomendados, recuperados):
    if not esperados:
        vazio = not recomendados
        return {"acerto_1": vazio, "acerto_qualquer": vazio, "recall_busca": None}
    return {
        "acerto_1": bool(recomendados) and recomendados[0] in esperados,
        "acerto_qualquer": any(t in esperados for t in recomendados),
        "recall_busca": sum(e in recuperados for e in esperados) / len(esperados),
    }


def media(valores):
    valores = [v for v in valores if v is not None]
    return round(sum(valores) / len(valores), 3) if valores else None


def resumo(resultados):
    return {
        "pedidos": len(resultados),
        "acerto_1": media([float(r["acerto_1"]) for r in resultados]),
        "acerto_qualquer": media([float(r["acerto_qualquer"]) for r in resultados]),
        "recall_busca": media([r["recall_busca"] for r in resultados]),
        "faithfulness": media([r.get("notas", {}).get("faithfulness") for r in resultados]),
        "answer_relevancy": media([r.get("notas", {}).get("answer_relevancy") for r in resultados]),
        "ragas_falhas": sum(1 for r in resultados if r.get("ragas_status") not in (None, "CONCLUIDA")),
    }


# ---------- chamadas ao core ----------

class Core:
    def __init__(self, base_url, usuario, senha):
        self.base_url = base_url.rstrip("/")
        token = base64.b64encode(f"{usuario}:{senha}".encode()).decode()
        self.cabecalhos = {"Authorization": f"Basic {token}", "Content-Type": "application/json"}

    def chamar(self, metodo, caminho, corpo=None, timeout=120):
        dados = json.dumps(corpo).encode() if corpo is not None else None
        pedido = urllib.request.Request(self.base_url + caminho, dados, self.cabecalhos, method=metodo)
        with urllib.request.urlopen(pedido, timeout=timeout) as resposta:
            return json.load(resposta)

    def recomendar(self, pedido, tentativas=3, espera=20):
        corpo = {"colaboradorId": 0, "nivel": pedido["nivel"], "competencias": pedido["competencias"]}
        for tentativa in range(tentativas):
            try:
                return self.chamar("POST", "/api/recomendacoes", corpo)
            except Exception:  # 429/503 do Gemini: espera e tenta de novo
                if tentativa == tentativas - 1:
                    raise
                time.sleep(espera)

    def trace_mais_recente(self, pergunta):
        traces = self.chamar("GET", "/api/recomendacoes/traces")
        return next((t for t in traces if t["pergunta"] == pergunta), None)

    def avaliar_ragas(self, trace_id, limite_s=600):  # fila + retries de 30 s, 60 s e 120 s
        job = self.chamar("POST", f"/api/recomendacoes/traces/{trace_id}/avaliacao")
        fim = time.time() + limite_s
        while job["status"] in ("PENDENTE", "EM_EXECUCAO") and time.time() < fim:
            time.sleep(3)
            job = self.chamar("GET", f"/api/recomendacoes/avaliacoes/{job['id']}")
        return job


# ---------- execucao ----------

def avaliar_pedido(core, pedido, com_ragas, pausa_ragas):
    resposta = core.recomendar(pedido)
    recomendados = [c["titulo"] for c in resposta.get("cursos", [])]
    trace = core.trace_mais_recente(consulta(pedido))
    recuperados = titulos_recuperados(trace["contextos"]) if trace else []
    resultado = {**pedido, "recomendados": recomendados, "recuperados": recuperados,
                 "trace_id": trace["id"] if trace else None,
                 **metricas(pedido["esperados"], recomendados, recuperados)}
    if com_ragas and trace:
        resultado.update(ragas_com_nova_tentativa(core, trace["id"], pausa_ragas))
    return resultado


def ragas_com_nova_tentativa(core, trace_id, pausa_ragas, tentativas=2):
    """O juiz do plano gratuito as vezes falha (504/429 do Google): tenta de novo depois de uma pausa."""
    job = {}
    for _ in range(tentativas):
        time.sleep(pausa_ragas)  # limite por minuto do plano gratuito
        job = core.avaliar_ragas(trace_id)
        if job.get("status") == "CONCLUIDA":
            break
    return {"notas": job.get("notas") or {}, "ragas_status": job.get("status"), "ragas_erro": job.get("erro")}


def linha(r):
    marca = "OK  " if r["acerto_1"] else "ERRO"
    recall = "-" if r["recall_busca"] is None else f"{r['recall_busca']:.2f}"
    return f"{marca} {r['nivel']:<13} {', '.join(r['competencias']):<28} recall={recall} -> {r['recomendados']}{ragas(r)}"


def ragas(r):
    if "ragas_status" not in r:
        return ""
    if r["ragas_status"] != "CONCLUIDA":
        return f" | RAGAS falhou: {(r.get('ragas_erro') or r['ragas_status'])[:60]}"
    notas = r["notas"]
    return f" | faith={notas.get('faithfulness')} relev={notas.get('answer_relevancy')}"


def main():
    args = argparse.ArgumentParser(description="Avalia o RAG com o conjunto fixo de pedidos.")
    args.add_argument("--base-url", default="http://localhost:8080")
    args.add_argument("--usuario", default="admin")
    args.add_argument("--pedidos", default=str(RAIZ / "seed" / "avaliacao-rag.json"))
    args.add_argument("--ragas", action="store_true", help="tambem roda o RAGAS em cada trace (gasta cota)")
    args.add_argument("--pausa", type=float, default=6, help="segundos entre pedidos")
    args.add_argument("--pausa-ragas", type=float, default=0, help="segundos antes de cada avaliacao RAGAS (a fila ja controla o ritmo)")
    args.add_argument("--saida", default=str(RAIZ / "seed" / "resultados"))
    opcoes = args.parse_args()

    senha = os.getenv("CORE_ADMIN_PASSWORD") or getpass.getpass(f"Senha do usuario {opcoes.usuario}: ")
    core = Core(opcoes.base_url, opcoes.usuario, senha)
    pedidos = json.loads(Path(opcoes.pedidos).read_text(encoding="utf-8"))["pedidos"]

    resultados = []
    for pedido in pedidos:
        resultado = avaliar_pedido(core, pedido, opcoes.ragas, opcoes.pausa_ragas)
        resultados.append(resultado)
        print(linha(resultado), flush=True)
        time.sleep(opcoes.pausa)

    total = resumo(resultados)
    print("\nRESUMO:", json.dumps(total, ensure_ascii=False))
    pasta = Path(opcoes.saida)
    pasta.mkdir(parents=True, exist_ok=True)
    arquivo = pasta / f"avaliacao-{datetime.now():%Y%m%d-%H%M%S}.json"
    arquivo.write_text(json.dumps({"resumo": total, "resultados": resultados}, ensure_ascii=False, indent=2),
                       encoding="utf-8")
    print("relatorio:", arquivo)


if __name__ == "__main__":
    main()
