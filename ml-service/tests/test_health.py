from dataclasses import replace

from fastapi.testclient import TestClient

from app.main import criar_app
from app.modelo.repositorio import RepositorioModelos
from app.modelo.treino import treinar_e_salvar


def test_health_sem_modelo(config):
    app = criar_app(replace(config, treinar_modelo_inicial=False))
    with TestClient(app) as client:
        resp = client.get("/health")
    assert resp.status_code == 200
    assert resp.json() == {"status": "UP", "modeloVersao": None}


def test_health_mostra_versao_sem_precisar_classificar_antes(config):
    with TestClient(criar_app(config)) as client:
        resp = client.get("/health")
    assert resp.json() == {"status": "UP", "modeloVersao": "v1"}


def test_health_acompanha_versao_nova_publicada_pelo_worker(config, dataset_exemplo):
    with TestClient(criar_app(config)) as client:
        assert client.get("/health").json()["modeloVersao"] == "v1"

        # o worker treina a v2; nenhuma classificacao acontece no meio
        treinar_e_salvar(RepositorioModelos(config.modelos_dir), dataset_exemplo,
                         "datasets/avaliacoes.csv")

        assert client.get("/health").json()["modeloVersao"] == "v2"
