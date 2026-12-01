"""Regras do worker sem RabbitMQ (publicador falso)."""

import json
from dataclasses import replace

import pytest

from app.modelo.treino import treinar_e_salvar
from app.worker.processador import Acao, ProcessadorTreinamento
from app.worker.processados import RegistroProcessados
from tests import contratos


class PublicadorFalso:
    def __init__(self):
        self.status: list[dict] = []
        self.reenfileiradas: list[tuple[bytes, int]] = []

    def publicar_status(self, mensagem):
        corpo = json.loads(mensagem.model_dump_json())
        contratos.validar("treinamento.status", corpo)
        self.status.append(corpo)

    def reenfileirar(self, corpo, tentativa):
        self.reenfileiradas.append((corpo, tentativa))

    @property
    def sequencia(self) -> list[str]:
        return [s["status"] for s in self.status]


@pytest.fixture
def publicador():
    return PublicadorFalso()


@pytest.fixture
def registro(config):
    r = RegistroProcessados.no_repositorio(config.modelos_dir)
    yield r
    r.fechar()


@pytest.fixture
def processador(config, repo, registro, publicador):
    return ProcessadorTreinamento(config, repo, registro, publicador)


def _corpo(**campos) -> bytes:
    return json.dumps(contratos.exemplo("treinamento.solicitado", **campos)).encode()


def test_exemplo_do_contrato_e_valido():
    contratos.validar("treinamento.solicitado", contratos.exemplo("treinamento.solicitado"))


def test_caminho_feliz_gera_versao_e_publica_status(processador, publicador, repo):
    assert processador.processar(_corpo()) is Acao.ACK

    assert publicador.sequencia == ["EM_EXECUCAO", "CONCLUIDO"]
    concluido = publicador.status[-1]
    assert concluido["solicitacaoId"] == 10
    assert concluido["modeloVersao"] == "v1"
    assert concluido["erro"] is None
    assert repo.versao_atual() == "v1"
    # cada mensagem de status tem id proprio
    assert publicador.status[0]["id"] != publicador.status[1]["id"]


def test_mensagem_duplicada_e_ignorada(processador, publicador, repo):
    corpo = _corpo()
    assert processador.processar(corpo) is Acao.ACK
    assert processador.processar(corpo) is Acao.ACK

    assert publicador.sequencia == ["EM_EXECUCAO", "CONCLUIDO"]
    assert repo.listar_versoes() == ["v1"]


def test_idempotencia_sobrevive_a_reinicio(config, repo, publicador):
    corpo = _corpo()
    r1 = RegistroProcessados.no_repositorio(config.modelos_dir)
    ProcessadorTreinamento(config, repo, r1, publicador).processar(corpo)
    r1.fechar()

    r2 = RegistroProcessados.no_repositorio(config.modelos_dir)   # "worker reiniciou"
    assert ProcessadorTreinamento(config, repo, r2, publicador).processar(corpo) is Acao.ACK
    r2.fechar()
    assert repo.listar_versoes() == ["v1"]


def test_falha_reenfileira_com_proxima_tentativa(processador, publicador):
    corpo = _corpo(datasetRef="nao-existe.csv")
    assert processador.processar(corpo, tentativa=0) is Acao.ACK
    assert publicador.reenfileiradas == [(corpo, 1)]
    assert publicador.sequencia == ["EM_EXECUCAO"]

    assert processador.processar(corpo, tentativa=1) is Acao.ACK
    assert publicador.reenfileiradas[-1] == (corpo, 2)
    # EM_EXECUCAO so na primeira tentativa
    assert publicador.sequencia == ["EM_EXECUCAO"]


def test_ultima_tentativa_publica_falhou_e_vai_para_dlq(processador, publicador, config):
    corpo = _corpo(datasetRef="nao-existe.csv")
    assert processador.processar(corpo, tentativa=config.max_tentativas) is Acao.DLQ

    assert publicador.reenfileiradas == []
    falhou = publicador.status[-1]
    assert falhou["status"] == "FALHOU"
    assert "nao encontrado" in falhou["erro"]
    assert falhou["modeloVersao"] is None

    # se a mensagem voltar da DLQ por engano, nao e processada de novo
    assert processador.processar(corpo, tentativa=0) is Acao.ACK
    assert publicador.sequencia == ["FALHOU"]


def test_falha_temporaria_se_recupera_na_nova_tentativa(config, repo, registro, publicador):
    chamadas = {"n": 0}

    def treino_instavel(*args):
        chamadas["n"] += 1
        if chamadas["n"] == 1:
            raise OSError("disco ocupado")
        return treinar_e_salvar(*args)

    proc = ProcessadorTreinamento(config, repo, registro, publicador, treinar=treino_instavel)
    corpo = _corpo()

    assert proc.processar(corpo, tentativa=0) is Acao.ACK
    assert publicador.reenfileiradas == [(corpo, 1)]
    assert proc.processar(corpo, tentativa=1) is Acao.ACK
    assert publicador.sequencia == ["EM_EXECUCAO", "CONCLUIDO"]


def test_max_tentativas_configuravel(config, repo, registro, publicador):
    proc = ProcessadorTreinamento(replace(config, max_tentativas=1), repo, registro, publicador)
    corpo = _corpo(datasetRef="nao-existe.csv")
    assert proc.processar(corpo, tentativa=0) is Acao.ACK
    assert proc.processar(corpo, tentativa=1) is Acao.DLQ


@pytest.mark.parametrize(
    "corpo",
    [
        b"nao e json",
        b"{}",
        json.dumps({**contratos.exemplo("treinamento.solicitado"), "extra": 1}).encode(),
        json.dumps({**contratos.exemplo("treinamento.solicitado"), "id": "nao-e-uuid"}).encode(),
    ],
)
def test_mensagem_fora_do_contrato_vai_direto_para_dlq(processador, publicador, corpo):
    assert processador.processar(corpo) is Acao.DLQ
    assert publicador.status == []
    assert publicador.reenfileiradas == []
