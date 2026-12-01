"""Worker da fila avaliacao.solicitada, sem RabbitMQ nem Gemini (tudo falso)."""
import json
from pathlib import Path
from types import SimpleNamespace

import pytest

from worker import rabbit
from worker.config import Config
from worker.mensagens import AvaliacaoSolicitada, AvaliacaoStatusMensagem, StatusAvaliacao
from worker.processador import Acao, ProcessadorAvaliacao, falha_passageira, resumo
from worker.processados import RegistroProcessados
from worker.topologia import Topologia

CONTRATOS = Path(__file__).resolve().parents[2] / "contracts" / "mensagens"


def exemplo(nome):
    return json.loads((CONTRATOS / f"{nome}.schema.json").read_text(encoding="utf-8"))["examples"][0]


SOLICITADA = exemplo("avaliacao.solicitada")
CORPO = json.dumps(SOLICITADA).encode()


class PublicadorFalso:
    def __init__(self):
        self.status, self.retries = [], []

    def publicar_status(self, mensagem):
        self.status.append(mensagem)

    def reenfileirar(self, corpo, tentativa):
        self.retries.append((corpo, tentativa))


class Falha429(Exception):
    pass


@pytest.fixture
def config(tmp_path):
    return Config("localhost", 5672, "guest", "guest", max_tentativas=3, backoff_base_segundos=30, data_dir=tmp_path)


@pytest.fixture
def registro(tmp_path):
    r = RegistroProcessados(tmp_path / "processados.sqlite3")
    yield r
    r.fechar()


def processador(config, registro, publicador, avaliar):
    return ProcessadorAvaliacao(config, registro, publicador, avaliar=avaliar)


# ---------- contratos ----------

def test_exemplo_do_contrato_solicitada_e_aceito():
    msg = AvaliacaoSolicitada.model_validate(SOLICITADA)

    assert msg.traceId == 9
    assert msg.contextos


def test_campo_fora_do_contrato_e_recusado():
    with pytest.raises(Exception):
        AvaliacaoSolicitada.model_validate({**SOLICITADA, "colaboradorId": 42})


def test_exemplo_do_contrato_status_e_aceito():
    msg = AvaliacaoStatusMensagem.model_validate(exemplo("avaliacao.status"))

    assert msg.status is StatusAvaliacao.CONCLUIDA
    assert msg.notas["faithfulness"] == 1.0


# ---------- topologia ----------

def test_filas_iguais_as_do_core_e_retries_de_30_60_120_segundos():
    t = Topologia()

    assert t.solicitada == "avaliacao.solicitada"
    assert t.status == "avaliacao.status"
    assert t.argumentos_com_dlq(t.solicitada) == {
        "x-dead-letter-exchange": "", "x-dead-letter-routing-key": "avaliacao.solicitada.dlq"}
    assert [Topologia.espera_ms(n, 30) for n in (1, 2, 3)] == [30000, 60000, 120000]


def test_declarar_cria_filas_principais_dlqs_e_retries():
    declaradas = {}
    canal = SimpleNamespace(queue_declare=lambda queue, durable, arguments=None: declaradas.update({queue: arguments}))

    Topologia().declarar(canal, max_tentativas=3, backoff_base_segundos=30)

    assert declaradas["avaliacao.solicitada.retry.2"] == {
        "x-message-ttl": 60000, "x-dead-letter-exchange": "", "x-dead-letter-routing-key": "avaliacao.solicitada"}
    assert set(declaradas) == {
        "avaliacao.solicitada", "avaliacao.solicitada.dlq", "avaliacao.status", "avaliacao.status.dlq",
        "avaliacao.solicitada.retry.1", "avaliacao.solicitada.retry.2", "avaliacao.solicitada.retry.3"}


# ---------- processador ----------

def test_sucesso_publica_em_execucao_e_concluida_com_as_notas(config, registro):
    pub = PublicadorFalso()

    acao = processador(config, registro, pub, lambda msg: {"faithfulness": 1.0}).processar(CORPO)

    assert acao is Acao.ACK
    assert [s.status for s in pub.status] == [StatusAvaliacao.EM_EXECUCAO, StatusAvaliacao.CONCLUIDA]
    assert pub.status[1].notas == {"faithfulness": 1.0}
    assert str(pub.status[1].avaliacaoId) == SOLICITADA["avaliacaoId"]
    assert registro.ja_processado(SOLICITADA["id"])


def test_mensagem_repetida_e_ignorada(config, registro):
    registro.marcar(SOLICITADA["id"], "CONCLUIDA")
    pub, chamadas = PublicadorFalso(), []

    acao = processador(config, registro, pub, lambda msg: chamadas.append(msg)).processar(CORPO)

    assert acao is Acao.ACK
    assert pub.status == [] and chamadas == []


@pytest.mark.parametrize("corpo", [b"{nao e json", json.dumps({**SOLICITADA, "extra": 1}).encode()])
def test_fora_do_contrato_vai_direto_para_a_dlq(config, registro, corpo):
    pub = PublicadorFalso()

    assert processador(config, registro, pub, lambda msg: {}).processar(corpo) is Acao.DLQ
    assert pub.status == [] and pub.retries == []


def test_429_vai_para_o_retry_sem_falhar(config, registro):
    pub = PublicadorFalso()

    def avaliar(msg):
        raise Falha429("ResourceExhausted: 429 quota\nlinha 2 enorme")

    acao = processador(config, registro, pub, avaliar).processar(CORPO, tentativa=0)

    assert acao is Acao.ACK
    assert pub.retries == [(CORPO, 1)]
    assert [s.status for s in pub.status] == [StatusAvaliacao.EM_EXECUCAO]
    assert not registro.ja_processado(SOLICITADA["id"])


def test_429_na_ultima_tentativa_vira_falhou_e_dlq(config, registro):
    pub = PublicadorFalso()

    def avaliar(msg):
        raise TimeoutError()

    acao = processador(config, registro, pub, avaliar).processar(CORPO, tentativa=3)

    assert acao is Acao.DLQ
    assert [s.status for s in pub.status] == [StatusAvaliacao.FALHOU]  # sem EM_EXECUCAO de novo
    assert pub.status[0].erro == "TimeoutError:"
    assert registro.ja_processado(SOLICITADA["id"])


def test_falha_definitiva_nao_gasta_tentativas(config, registro):
    pub = PublicadorFalso()

    def avaliar(msg):
        raise RuntimeError("LLM_API_KEY ausente")

    acao = processador(config, registro, pub, avaliar).processar(CORPO)

    assert acao is Acao.DLQ
    assert pub.retries == []
    assert pub.status[-1].status is StatusAvaliacao.FALHOU
    assert pub.status[-1].erro == "RuntimeError: LLM_API_KEY ausente"


@pytest.mark.parametrize("exc, esperado", [
    (Falha429("ResourceExhausted: 429 You exceeded your current quota"), True),
    (Exception("DeadlineExceeded: 504 Deadline expired"), True),
    (TimeoutError(), True),
    (RuntimeError("LLM_API_KEY ausente"), False),
    (ValueError("contextos vazios"), False),
])
def test_classifica_falha_passageira(exc, esperado):
    assert falha_passageira(exc) is esperado


def test_resumo_fica_so_com_a_primeira_linha():
    assert resumo(Exception("429 quota\n" + "detalhe\n" * 50)) == "Exception: 429 quota"


# ---------- ligacao com o pika ----------

class CanalFalso:
    def __init__(self):
        self.acks, self.nacks, self.publicadas = [], [], []

    def basic_ack(self, delivery_tag):
        self.acks.append(delivery_tag)

    def basic_nack(self, delivery_tag, requeue):
        self.nacks.append((delivery_tag, requeue))

    def basic_publish(self, exchange, routing_key, body, properties, mandatory):
        self.publicadas.append((routing_key, properties))


def test_ao_receber_le_a_tentativa_do_header_e_da_nack_sem_requeue():
    canal, vistas = CanalFalso(), []
    proc = SimpleNamespace(processar=lambda corpo, tentativa: vistas.append(tentativa) or Acao.DLQ)

    rabbit._ao_receber(proc, canal, SimpleNamespace(delivery_tag=7),
                       SimpleNamespace(headers={rabbit.HEADER_TENTATIVAS: 2}), CORPO)

    assert vistas == [2]
    assert canal.nacks == [(7, False)] and canal.acks == []


def test_publicador_manda_retry_persistente_com_a_tentativa_no_header():
    canal = CanalFalso()

    rabbit.PublicadorRabbit(canal, Topologia()).reenfileirar(CORPO, 2)

    fila, props = canal.publicadas[0]
    assert fila == "avaliacao.solicitada.retry.2"
    assert props.headers == {rabbit.HEADER_TENTATIVAS: 2}
    assert props.delivery_mode == 2
