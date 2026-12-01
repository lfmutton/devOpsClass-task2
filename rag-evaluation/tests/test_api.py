import json

from fastapi.testclient import TestClient

import app


def test_health(client):
    assert client.get("/health").json() == {"status": "ok"}


def test_run_devolve_202_com_o_id_do_job(client, trace):
    resposta = client.post("/experiments/run", json=trace)

    assert resposta.status_code == 202
    assert resposta.json()["status"] == "running"
    assert len(resposta.json()["id"]) == 36


def test_job_concluido_guarda_as_notas(client, trace):
    job_id = client.post("/experiments/run", json=trace).json()["id"]

    job = client.get(f"/experiments/{job_id}").json()

    assert job["status"] == "completed"
    assert job["trace_id"] == 7
    assert job["scores"] == {"faithfulness": 0.9, "answer_relevancy": 0.8}
    assert "finished_at" in job


def test_sem_referencia_pede_so_as_duas_metricas(client, trace):
    job_id = client.post("/experiments/run", json=trace).json()["id"]

    job = client.get(f"/experiments/{job_id}").json()

    assert job["metrics_requested"] == ["faithfulness", "answer_relevancy"]
    assert job["reference_supplied"] is False


def test_com_referencia_pede_as_quatro_metricas(client, trace):
    job_id = client.post("/experiments/run", json={**trace, "reference": "Java Basico"}).json()["id"]

    job = client.get(f"/experiments/{job_id}").json()

    assert job["metrics_requested"] == [
        "faithfulness", "answer_relevancy", "context_precision", "context_recall"]
    assert job["reference_supplied"] is True


def test_referencia_so_com_espacos_conta_como_sem_referencia(client, trace):
    job_id = client.post("/experiments/run", json={**trace, "reference": "   "}).json()["id"]

    assert client.get(f"/experiments/{job_id}").json()["reference_supplied"] is False


def test_erro_na_avaliacao_marca_o_job_como_failed(client, trace, monkeypatch):
    def falha(req):
        raise RuntimeError("cota do Gemini esgotada")
    monkeypatch.setattr(app, "avaliar", falha)

    job_id = client.post("/experiments/run", json=trace).json()["id"]
    job = client.get(f"/experiments/{job_id}").json()

    assert job["status"] == "failed"
    assert job["error"] == "RuntimeError: cota do Gemini esgotada"
    assert "scores" not in job


def test_erro_longo_guarda_so_a_primeira_linha(client, trace, monkeypatch):
    # o 429 do Google vem com um dump de varias linhas; o front so precisa do resumo
    def falha(req):
        raise RuntimeError("429 cota esgotada\n" + "detalhe\n" * 50)
    monkeypatch.setattr(app, "avaliar", falha)

    job_id = client.post("/experiments/run", json=trace).json()["id"]

    assert client.get(f"/experiments/{job_id}").json()["error"] == "RuntimeError: 429 cota esgotada"


def test_id_invalido_devolve_400(client):
    assert client.get("/experiments/nao-e-uuid").status_code == 400


def test_job_inexistente_devolve_404(client):
    assert client.get("/experiments/00000000-0000-0000-0000-000000000000").status_code == 404


def test_contexts_vazio_e_recusado(client, trace):
    assert client.post("/experiments/run", json={**trace, "contexts": []}).status_code == 422


def test_pergunta_vazia_e_recusada(client, trace):
    assert client.post("/experiments/run", json={**trace, "question": ""}).status_code == 422


def test_lista_os_jobs_do_mais_novo_para_o_mais_antigo(client, trace, store):
    for i, criado in enumerate(["2026-11-01T10:00:00", "2026-11-03T10:00:00", "2026-11-02T10:00:00"]):
        job = {"id": f"0000000{i}-0000-0000-0000-000000000000", "created_at": criado}
        (store / f"{job['id']}.json").write_text(json.dumps(job), encoding="utf-8")

    datas = [j["created_at"] for j in client.get("/experiments").json()]

    assert datas == ["2026-11-03T10:00:00", "2026-11-02T10:00:00", "2026-11-01T10:00:00"]


def test_salvar_nao_deixa_arquivo_temporario(client, trace, store):
    client.post("/experiments/run", json=trace)

    assert list(store.glob("*.tmp")) == []
    assert len(list(store.glob("*.json"))) == 1


def test_na_subida_job_running_de_antes_do_restart_vira_failed(store):
    # o container caiu no meio da avaliacao: sem isso o job ficaria "running" para sempre
    preso = {"id": "11111111-1111-4111-8111-111111111111", "status": "running", "created_at": "2026-11-30T22:40:49"}
    pronto = {"id": "22222222-2222-4222-8222-222222222222", "status": "completed", "created_at": "2026-11-30T22:41:00",
              "scores": {"faithfulness": 1.0}}
    for job in (preso, pronto):
        (store / f"{job['id']}.json").write_text(json.dumps(job), encoding="utf-8")

    with TestClient(app.app) as cliente:  # o "with" roda a subida (lifespan)
        jobs = {j["id"]: j for j in cliente.get("/experiments").json()}

    assert jobs[preso["id"]]["status"] == "failed"
    assert "reiniciou" in jobs[preso["id"]]["error"]
    assert "finished_at" in jobs[preso["id"]]
    assert jobs[pronto["id"]] == pronto
