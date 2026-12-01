"""Testa o avaliar com o RAGAS de verdade, mas trocando o evaluate por um falso:
nenhuma chamada sai para o Gemini."""
import pandas as pd
import pytest
import ragas

import app


class ResultadoFalso:
    def __init__(self, notas):
        self.notas = notas

    def to_pandas(self):
        return pd.DataFrame([self.notas])


@pytest.fixture
def evaluate_falso(monkeypatch):
    chamadas = {}

    def evaluate(dataset, metrics, llm, embeddings, run_config, raise_exceptions):
        chamadas.update(registro=dataset.to_list()[0], metricas=[m.name for m in metrics],
                        llm=llm, run_config=run_config, raise_exceptions=raise_exceptions)
        return ResultadoFalso({m.name: 0.75 for m in metrics})

    monkeypatch.setattr(ragas, "evaluate", evaluate)
    monkeypatch.setenv("LLM_API_KEY", "chave-falsa-de-teste")
    return chamadas


def req(**extra):
    return app.EvaluateRequest(trace_id=1, question="pergunta", answer="resposta",
                               contexts=["contexto"], **extra)


def test_sem_chave_falha_antes_de_chamar_o_gemini(monkeypatch):
    monkeypatch.delenv("LLM_API_KEY", raising=False)

    with pytest.raises(RuntimeError, match="LLM_API_KEY ausente"):
        app.avaliar(req())


def test_sem_referencia_avalia_faithfulness_e_answer_relevancy(evaluate_falso):
    notas = app.avaliar(req())

    assert notas == {"faithfulness": 0.75, "answer_relevancy": 0.75}
    assert "ground_truth" not in evaluate_falso["registro"]
    assert evaluate_falso["raise_exceptions"] is True


def test_com_referencia_manda_o_ground_truth_e_as_quatro_metricas(evaluate_falso):
    notas = app.avaliar(req(reference="  Java Basico  "))

    assert set(notas) == {"faithfulness", "answer_relevancy", "context_precision", "context_recall"}
    assert evaluate_falso["registro"]["ground_truth"] == "Java Basico"


def test_manda_o_trace_no_formato_do_ragas(evaluate_falso):
    app.avaliar(req())

    assert evaluate_falso["registro"] == {
        "question": "pergunta", "answer": "resposta", "contexts": ["contexto"]}


def test_juiz_usa_o_modelo_do_ambiente(evaluate_falso, monkeypatch):
    monkeypatch.setenv("RAGAS_JUDGE_MODEL", "gemini-juiz-teste")

    app.avaliar(req())

    assert evaluate_falso["llm"].langchain_llm.model.endswith("gemini-juiz-teste")


def test_limita_tentativas_e_tempo_para_o_job_nao_travar(evaluate_falso, monkeypatch):
    # com a cota do Gemini esgotada (429), sem limite o job ficava "running" para sempre
    monkeypatch.setattr(app, "TENTATIVAS", 1)
    monkeypatch.setattr(app, "TIMEOUT_SEGUNDOS", 30)

    app.avaliar(req())

    assert evaluate_falso["run_config"].max_retries == 1
    assert evaluate_falso["run_config"].timeout == 30
    assert evaluate_falso["llm"].langchain_llm.max_retries == 1
    assert evaluate_falso["llm"].langchain_llm.timeout == 30


@pytest.mark.parametrize("valor, esperado", [(0.5, 0.5), (1, 1.0), (None, None), (float("nan"), None)])
def test_nota_converte_nan_em_null(valor, esperado):
    assert app.nota(valor) == esperado
