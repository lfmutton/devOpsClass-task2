"""Testes de integracao com o RabbitMQ do docker compose.

Pulados automaticamente se o RabbitMQ nao estiver acessivel. As credenciais vem
das variaveis de ambiente, depois do .env da raiz (opcional) e, por fim, dos
mesmos padroes do docker-compose.yml (plataforma/plataforma).
Cada teste usa filas com prefixo unico e as apaga no final.
"""

import json
import os
import time
from dataclasses import replace
from uuid import uuid4

import pika
import pytest
from pika.exceptions import AMQPError

from app.config import BASE_DIR, carregar_config
from app.worker.processados import RegistroProcessados
from app.worker.rabbit import HEADER_TENTATIVAS, conectar, configurar_consumidor
from app.worker.topologia import Topologia
from tests import contratos

pytestmark = pytest.mark.rabbitmq


# mesmos padroes do docker-compose.yml, que sobe sem .env
PADROES_COMPOSE = {"RABBITMQ_USER": "plataforma", "RABBITMQ_PASSWORD": "plataforma"}


def _carregar_env_da_raiz() -> None:
    env = BASE_DIR.parent / ".env"
    if env.exists():
        for linha in env.read_text(encoding="utf-8").splitlines():
            chave, sep, valor = linha.partition("=")
            chave, valor = chave.strip(), valor.strip()
            # valor vazio no .env: o compose usa o padrao, entao aqui tambem
            if sep and valor and chave.startswith("RABBITMQ_") and chave not in os.environ:
                os.environ[chave] = valor
    for chave, valor in PADROES_COMPOSE.items():
        os.environ.setdefault(chave, valor)


@pytest.fixture
def config_rabbit(config):
    _carregar_env_da_raiz()
    env = carregar_config()
    return replace(
        config,
        rabbitmq_host=env.rabbitmq_host,
        rabbitmq_port=env.rabbitmq_port,
        rabbitmq_user=env.rabbitmq_user,
        rabbitmq_password=env.rabbitmq_password,
        max_tentativas=3,
        backoff_base_segundos=0.1,   # retries em 0.1s, 0.2s e 0.4s
    )


@pytest.fixture
def ambiente(config_rabbit, repo):
    try:
        conexao_worker = conectar(config_rabbit)
        conexao_teste = conectar(config_rabbit)
    except AMQPError as exc:
        pytest.skip(f"RabbitMQ indisponivel: {exc}")

    topologia = Topologia(prefixo=f"teste-{uuid4().hex[:8]}.")
    registro = RegistroProcessados.no_repositorio(config_rabbit.modelos_dir)
    configurar_consumidor(conexao_worker, config_rabbit, topologia, repo, registro)
    canal_teste = conexao_teste.channel()

    yield conexao_worker, canal_teste, topologia

    topologia.remover(canal_teste, config_rabbit.max_tentativas)
    registro.fechar()
    conexao_worker.close()
    conexao_teste.close()


def _publicar(canal, fila: str, mensagem: dict) -> None:
    canal.basic_publish(
        exchange="", routing_key=fila, body=json.dumps(mensagem).encode(),
        properties=pika.BasicProperties(content_type="application/json",
                                        delivery_mode=pika.DeliveryMode.Persistent),
    )


def _coletar(canal_teste, fila_status: str) -> list[dict]:
    recebidas = []
    while True:
        method, _, corpo = canal_teste.basic_get(queue=fila_status, auto_ack=True)
        if method is None:
            return recebidas
        recebidas.append(json.loads(corpo))


def _rodar_worker_ate(conexao_worker, canal_teste, fila_status: str, condicao,
                      timeout: float = 20) -> list[dict]:
    """Roda o worker e coleta as mensagens de status ate condicao(status) ser verdadeira."""
    recebidas: list[dict] = []
    fim = time.monotonic() + timeout
    while time.monotonic() < fim:
        conexao_worker.process_data_events(time_limit=0.1)
        recebidas += _coletar(canal_teste, fila_status)
        if condicao(recebidas):
            return recebidas
    pytest.fail(f"tempo esgotado; status recebidos: {recebidas}")


def _rodar_worker_por(conexao_worker, segundos: float) -> None:
    fim = time.monotonic() + segundos
    while time.monotonic() < fim:
        conexao_worker.process_data_events(time_limit=0.1)


def test_treinamento_pela_fila_gera_nova_versao(ambiente, repo):
    conexao_worker, canal, topologia = ambiente
    _publicar(canal, topologia.solicitado, contratos.exemplo("treinamento.solicitado", novo_id=True))

    status = _rodar_worker_ate(conexao_worker, canal, topologia.status,
                               lambda s: any(m["status"] == "CONCLUIDO" for m in s))

    assert [m["status"] for m in status] == ["EM_EXECUCAO", "CONCLUIDO"]
    for m in status:
        contratos.validar("treinamento.status", m)
    assert status[-1]["modeloVersao"] == "v1"
    assert repo.versao_atual() == "v1"


def test_mensagem_duplicada_gera_uma_versao_so(ambiente, repo):
    conexao_worker, canal, topologia = ambiente
    msg = contratos.exemplo("treinamento.solicitado", novo_id=True)
    _publicar(canal, topologia.solicitado, msg)
    _publicar(canal, topologia.solicitado, msg)

    status = _rodar_worker_ate(conexao_worker, canal, topologia.status,
                               lambda s: any(m["status"] == "CONCLUIDO" for m in s))
    # da tempo de a duplicada ser consumida
    _rodar_worker_por(conexao_worker, 1.0)
    status += _coletar(canal, topologia.status)

    assert [m["status"] for m in status].count("CONCLUIDO") == 1
    assert repo.listar_versoes() == ["v1"]
    assert canal.queue_declare(queue=topologia.solicitado, passive=True).method.message_count == 0


def test_falha_persistente_tenta_3_vezes_e_vai_para_dlq(ambiente, repo):
    conexao_worker, canal, topologia = ambiente
    msg = contratos.exemplo("treinamento.solicitado", novo_id=True, datasetRef="nao-existe.csv")
    _publicar(canal, topologia.solicitado, msg)

    status = _rodar_worker_ate(conexao_worker, canal, topologia.status,
                               lambda s: any(m["status"] == "FALHOU" for m in s))

    assert [m["status"] for m in status] == ["EM_EXECUCAO", "FALHOU"]
    contratos.validar("treinamento.status", status[-1])
    assert repo.versao_atual() is None

    method, props, corpo = canal.basic_get(queue=topologia.dlq(topologia.solicitado), auto_ack=True)
    assert method is not None, "a mensagem deveria estar na DLQ"
    assert json.loads(corpo)["id"] == msg["id"]
    assert props.headers[HEADER_TENTATIVAS] == 3
