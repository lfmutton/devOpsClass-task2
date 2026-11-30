from dataclasses import replace

import numpy as np
import pytest
from fastapi.testclient import TestClient

from app.main import criar_app
from app.modelo.repositorio import RepositorioModelos


class ModeloFixo:
    """Modelo falso que sempre responde o mesmo nivel (usado no teste de hot reload)."""

    classes_ = np.array(["AVANCADO", "INICIANTE", "INTERMEDIARIO"])

    def __init__(self, nivel: str):
        self.nivel = nivel

    def predict_proba(self, X):
        linha = (self.classes_ == self.nivel).astype(float)
        return np.tile(linha, (len(X), 1))


def _body(*valores: int) -> dict:
    return {
        "colaboradorId": 42,
        "respostas": [{"competencia": f"c{i}", "valor": v} for i, v in enumerate(valores)],
    }


@pytest.fixture
def client(config):
    with TestClient(criar_app(config)) as c:
        yield c


def test_exemplo_do_contrato(client):
    resp = client.post(
        "/classificacoes",
        json={
            "colaboradorId": 42,
            "respostas": [
                {"competencia": "java", "valor": 4},
                {"competencia": "sql", "valor": 2},
            ],
        },
    )
    assert resp.status_code == 200
    corpo = resp.json()
    assert set(corpo) == {"nivel", "confianca", "modeloVersao"}
    assert corpo["nivel"] in {"INICIANTE", "INTERMEDIARIO", "AVANCADO"}
    assert 0 <= corpo["confianca"] <= 1
    assert corpo["modeloVersao"] == "v1"


def test_notas_baixas_e_altas(client):
    assert client.post("/classificacoes", json=_body(0, 1, 1, 0)).json()["nivel"] == "INICIANTE"
    assert client.post("/classificacoes", json=_body(5, 5, 4, 5)).json()["nivel"] == "AVANCADO"


@pytest.mark.parametrize(
    "body",
    [
        {"colaboradorId": 1, "respostas": []},
        {"colaboradorId": 1, "respostas": [{"competencia": "java", "valor": 6}]},
        {"colaboradorId": 1, "respostas": [{"competencia": "", "valor": 3}]},
        {"respostas": [{"competencia": "java", "valor": 3}]},
        {"colaboradorId": "abc", "respostas": [{"competencia": "java", "valor": 3}]},
    ],
)
def test_requisicao_invalida_devolve_400_com_erro(client, body):
    resp = client.post("/classificacoes", json=body)
    assert resp.status_code == 400
    assert isinstance(resp.json()["erro"], str) and resp.json()["erro"]


def test_sem_modelo_devolve_503(config):
    app = criar_app(replace(config, treinar_modelo_inicial=False))
    with TestClient(app) as c:
        resp = c.post("/classificacoes", json=_body(3, 3))
    assert resp.status_code == 503
    assert resp.json() == {"erro": "modelo nao carregado"}


def test_dataset_inicial_ausente_sobe_e_responde_503(config):
    app = criar_app(replace(config, dataset_inicial="nao-existe.csv"))
    with TestClient(app) as c:
        assert c.get("/health").status_code == 200
        assert c.post("/classificacoes", json=_body(3, 3)).status_code == 503


def test_hot_reload_usa_versao_nova_sem_reiniciar(client, config):
    antes = client.post("/classificacoes", json=_body(0, 0, 0)).json()
    assert antes["modeloVersao"] == "v1"
    assert antes["nivel"] == "INICIANTE"

    # o worker publicaria uma versao nova; aqui gravamos direto no repositorio
    RepositorioModelos(config.modelos_dir).salvar(ModeloFixo("AVANCADO"), {})

    depois = client.post("/classificacoes", json=_body(0, 0, 0)).json()
    assert depois["modeloVersao"] == "v2"
    assert depois["nivel"] == "AVANCADO"
    assert depois["confianca"] == 1.0


def test_modelo_que_aparece_depois_da_api_subir(config):
    """API sobe sem modelo (503) e passa a responder quando a v1 e publicada."""
    app = criar_app(replace(config, treinar_modelo_inicial=False))
    with TestClient(app) as c:
        assert c.post("/classificacoes", json=_body(3)).status_code == 503
        RepositorioModelos(config.modelos_dir).salvar(ModeloFixo("INTERMEDIARIO"), {})
        resp = c.post("/classificacoes", json=_body(3))
    assert resp.status_code == 200
    assert resp.json()["nivel"] == "INTERMEDIARIO"


def test_versao_corrompida_mantem_a_anterior(client, config):
    assert client.post("/classificacoes", json=_body(2)).json()["modeloVersao"] == "v1"

    repo = RepositorioModelos(config.modelos_dir)
    (config.modelos_dir / "v2").mkdir()
    repo._publicar("v2")          # LATEST aponta para uma versao sem arquivos

    resp = client.post("/classificacoes", json=_body(2))
    assert resp.status_code == 200
    assert resp.json()["modeloVersao"] == "v1"
