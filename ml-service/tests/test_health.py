from dataclasses import replace

from fastapi.testclient import TestClient

from app.main import criar_app


def test_health_sem_modelo(config):
    app = criar_app(replace(config, treinar_modelo_inicial=False))
    with TestClient(app) as client:
        resp = client.get("/health")
    assert resp.status_code == 200
    assert resp.json() == {"status": "UP", "modeloVersao": None}


def test_health_com_modelo(config):
    with TestClient(criar_app(config)) as client:
        client.post("/classificacoes", json={"colaboradorId": 1,
                                             "respostas": [{"competencia": "java", "valor": 3}]})
        resp = client.get("/health")
    assert resp.json() == {"status": "UP", "modeloVersao": "v1"}
