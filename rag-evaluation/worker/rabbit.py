"""Ligacao do processador com o RabbitMQ (pika), como no worker do ml."""

import logging
import time
from functools import partial

import pika
from pika.adapters.blocking_connection import BlockingChannel
from pika.exceptions import AMQPError

from worker.config import Config, carregar_config
from worker.mensagens import AvaliacaoStatusMensagem
from worker.processador import Acao, ProcessadorAvaliacao
from worker.processados import RegistroProcessados
from worker.topologia import Topologia

log = logging.getLogger(__name__)

HEADER_TENTATIVAS = "x-tentativas"
# uma avaliacao por vez: respeita o limite por minuto do Gemini gratuito
PREFETCH = 1
ESPERA_RECONEXAO_SEGUNDOS = 5


def conectar(config: Config) -> pika.BlockingConnection:
    return pika.BlockingConnection(
        pika.ConnectionParameters(
            host=config.rabbitmq_host,
            port=config.rabbitmq_port,
            credentials=pika.PlainCredentials(config.rabbitmq_user, config.rabbitmq_password),
            # o RAGAS roda dentro do callback (ate alguns minutos): heartbeat folgado
            heartbeat=600,
            blocked_connection_timeout=300,
        )
    )


class PublicadorRabbit:
    def __init__(self, canal: BlockingChannel, topologia: Topologia):
        self._canal = canal
        self._topologia = topologia

    def publicar_status(self, mensagem: AvaliacaoStatusMensagem) -> None:
        self._publicar(self._topologia.status, mensagem.model_dump_json().encode(), message_id=str(mensagem.id))

    def reenfileirar(self, corpo: bytes, tentativa: int) -> None:
        self._publicar(self._topologia.retry(tentativa), corpo, headers={HEADER_TENTATIVAS: tentativa})

    def _publicar(self, fila: str, corpo: bytes, **props) -> None:
        # com confirm_delivery + mandatory, falha ao publicar vira excecao
        self._canal.basic_publish(
            exchange="",
            routing_key=fila,
            body=corpo,
            properties=pika.BasicProperties(
                content_type="application/json",
                delivery_mode=pika.DeliveryMode.Persistent,
                **props,
            ),
            mandatory=True,
        )


def _ao_receber(processador: ProcessadorAvaliacao, canal: BlockingChannel,
                method, properties: pika.BasicProperties, corpo: bytes) -> None:
    tentativa = int((properties.headers or {}).get(HEADER_TENTATIVAS, 0))
    acao = processador.processar(corpo, tentativa)
    if acao is Acao.ACK:
        canal.basic_ack(delivery_tag=method.delivery_tag)
    else:
        canal.basic_nack(delivery_tag=method.delivery_tag, requeue=False)


def configurar_consumidor(conexao: pika.BlockingConnection, config: Config, topologia: Topologia,
                          registro: RegistroProcessados) -> BlockingChannel:
    canal = conexao.channel()
    canal.confirm_delivery()
    topologia.declarar(canal, config.max_tentativas, config.backoff_base_segundos)
    canal.basic_qos(prefetch_count=PREFETCH)
    processador = ProcessadorAvaliacao(config, registro, PublicadorRabbit(canal, topologia))
    canal.basic_consume(queue=topologia.solicitada, on_message_callback=partial(_ao_receber, processador))
    return canal


def main() -> None:
    logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s: %(message)s")
    config = carregar_config()
    registro = RegistroProcessados.no_diretorio(config.data_dir)
    topologia = Topologia()

    while True:
        try:
            conexao = conectar(config)
            canal = configurar_consumidor(conexao, config, topologia, registro)
            log.info("aguardando mensagens em %s", topologia.solicitada)
            canal.start_consuming()
        except KeyboardInterrupt:
            break
        except AMQPError as exc:
            # RabbitMQ fora do ar: as mensagens ficam na fila duravel ate voltarmos
            log.warning("sem conexao com o RabbitMQ (%s); tentando de novo em %ss", exc, ESPERA_RECONEXAO_SEGUNDOS)
            time.sleep(ESPERA_RECONEXAO_SEGUNDOS)
