"""Regra de processamento de `avaliacao.solicitada`, sem depender do pika.

Fluxo de uma mensagem (mesmo do worker do ml):
1. JSON invalido ou fora do contrato -> DLQ direto (tentar de novo nao adianta).
2. `id` ja processado -> ack e ignora (o outbox entrega "pelo menos uma vez").
3. Primeira tentativa -> publica EM_EXECUCAO.
4. Roda o RAGAS (Gemini como juiz):
   - deu certo -> publica CONCLUIDA com as notas, marca o id, ack;
   - falha passageira (429, 5xx, timeout) e ainda ha tentativas -> fila de retry N, ack;
   - falha definitiva (ex.: sem chave) ou ultima tentativa -> publica FALHOU, marca o id, nack -> DLQ.
"""

import logging
from collections.abc import Callable
from enum import Enum
from typing import Protocol
from uuid import uuid4

from pydantic import ValidationError

from worker.config import Config
from worker.mensagens import AvaliacaoSolicitada, AvaliacaoStatusMensagem, StatusAvaliacao
from worker.processados import RegistroProcessados

log = logging.getLogger(__name__)

# Falhas do Gemini que costumam passar sozinhas: vale tentar de novo depois de esperar.
FALHAS_PASSAGEIRAS = ("ResourceExhausted", "429", "DeadlineExceeded", "504", "ServiceUnavailable",
                      "503", "InternalServerError", "500", "TimeoutError", "Timeout")


def falha_passageira(exc: Exception) -> bool:
    texto = f"{type(exc).__name__}: {exc}"
    return any(marca in texto for marca in FALHAS_PASSAGEIRAS)


def resumo(exc: Exception) -> str:
    """So a primeira linha: o 429 do Google traz um dump enorme."""
    linhas = str(exc).strip().splitlines()
    return f"{type(exc).__name__}: {linhas[0][:300] if linhas else ''}".strip()


def avaliar_com_ragas(msg: AvaliacaoSolicitada) -> dict:
    """Reaproveita o avaliar() do servico (app.py), ja testado em tests/test_avaliar.py."""
    from app import EvaluateRequest, avaliar

    return avaliar(EvaluateRequest(trace_id=msg.traceId, question=msg.pergunta, answer=msg.resposta,
                                   contexts=msg.contextos, reference=msg.referencia))


class Acao(Enum):
    ACK = "ack"   # tirar a mensagem da fila
    DLQ = "dlq"   # nack sem requeue -> vai para a dead letter queue


class Publicador(Protocol):
    def publicar_status(self, mensagem: AvaliacaoStatusMensagem) -> None: ...

    def reenfileirar(self, corpo: bytes, tentativa: int) -> None: ...


class ProcessadorAvaliacao:
    def __init__(self, config: Config, registro: RegistroProcessados, publicador: Publicador,
                 avaliar: Callable[[AvaliacaoSolicitada], dict] = avaliar_com_ragas):
        self._config = config
        self._registro = registro
        self._publicador = publicador
        self._avaliar = avaliar

    def processar(self, corpo: bytes, tentativa: int = 0) -> Acao:
        try:
            msg = AvaliacaoSolicitada.model_validate_json(corpo)
        except ValidationError as exc:
            log.error("mensagem fora do contrato, indo para a DLQ: %s", exc)
            return Acao.DLQ

        if self._registro.ja_processado(str(msg.id)):
            log.info("mensagem %s ja processada, ignorando", msg.id)
            return Acao.ACK

        if tentativa == 0:
            self._status(msg, StatusAvaliacao.EM_EXECUCAO)

        try:
            notas = self._avaliar(msg)
        except Exception as exc:
            return self._tratar_falha(msg, corpo, tentativa, exc)

        log.info("avaliacao %s (trace %s) concluida: %s", msg.avaliacaoId, msg.traceId, notas)
        self._status(msg, StatusAvaliacao.CONCLUIDA, notas=notas)
        self._registro.marcar(str(msg.id), StatusAvaliacao.CONCLUIDA.value)
        return Acao.ACK

    def _tratar_falha(self, msg: AvaliacaoSolicitada, corpo: bytes, tentativa: int, exc: Exception) -> Acao:
        if falha_passageira(exc) and tentativa < self._config.max_tentativas:
            proxima = tentativa + 1
            log.warning("avaliacao %s falhou (%s); nova tentativa %d de %d",
                        msg.avaliacaoId, resumo(exc), proxima, self._config.max_tentativas)
            self._publicador.reenfileirar(corpo, proxima)
            return Acao.ACK

        log.error("avaliacao %s falhou de vez: %s", msg.avaliacaoId, resumo(exc))
        self._status(msg, StatusAvaliacao.FALHOU, erro=resumo(exc))
        self._registro.marcar(str(msg.id), StatusAvaliacao.FALHOU.value)
        return Acao.DLQ

    def _status(self, msg: AvaliacaoSolicitada, status: StatusAvaliacao,
                notas: dict | None = None, erro: str | None = None) -> None:
        self._publicador.publicar_status(
            AvaliacaoStatusMensagem(id=uuid4(), avaliacaoId=msg.avaliacaoId, status=status, notas=notas, erro=erro))
