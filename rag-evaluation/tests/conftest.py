import pytest
from fastapi.testclient import TestClient

import app


class ThreadSincrona:
    """Roda o job na hora, no lugar da thread, para o teste nao depender de tempo."""

    def __init__(self, target, args=(), daemon=None):
        self.target, self.args = target, args

    def start(self):
        self.target(*self.args)


@pytest.fixture
def store(tmp_path, monkeypatch):
    """Cada teste grava os jobs numa pasta temporaria propria."""
    monkeypatch.setattr(app, "STORE", tmp_path)
    return tmp_path


@pytest.fixture
def client(store, monkeypatch):
    monkeypatch.setattr(app.threading, "Thread", ThreadSincrona)
    # nenhum teste chama o Gemini: o avaliar padrao devolve notas fixas
    monkeypatch.setattr(app, "avaliar", lambda req: {"faithfulness": 0.9, "answer_relevancy": 0.8})
    return TestClient(app.app)


@pytest.fixture
def trace():
    return {
        "trace_id": 7,
        "question": "Nivel: INICIANTE. Competencias: java",
        "answer": "Curso: Java Basico. Motivo: cobre a base de java",
        "contexts": ["Java Basico: curso introdutorio de java"],
    }
