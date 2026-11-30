"""Regra de processamento de `treinamento.solicitado`, sem depender do pika.

Fluxo de uma mensagem:
1. JSON invalido ou fora do contrato -> DLQ direto (tentar de novo nao adianta).
2. `id` ja processado -> ack e ignora (idempotencia).
3. Primeira tentativa -> publica EM_EXECUCAO.
4. Treina e salva a nova versao:
   - deu certo -> publica CONCLUIDO com a modeloVersao, marca o id, ack;
   - falhou e ainda ha tentativas -> reenfileira na fila de retry N, ack;
   - falhou na ultima tentativa -> publica FALHOU, marca o id, nack -> DLQ.
"""

import logging
from collections.abc import Callable
from enum import Enum
from pathlib import Path
from typing import Protocol
from uuid import uuid4

from pydantic import ValidationError

from app.config import Config
from app.modelo.repositorio import RepositorioModelos
from app.modelo.treino import ResultadoTreino, resolver_dataset, treinar_e_salvar
from app.schemas import StatusTreinamento, TreinamentoSolicitado, TreinamentoStatusMensagem
from app.worker.processados import RegistroProcessados

log = logging.getLogger(__name__)

FuncaoTreino = Callable[[RepositorioModelos, Path, str], ResultadoTreino]


class Acao(Enum):
    ACK = "ack"   # tirar a mensagem da fila
    DLQ = "dlq"   # nack sem requeue -> vai para a dead letter queue


class Publicador(Protocol):
    def publicar_status(self, mensagem: TreinamentoStatusMensagem) -> None: ...

    def reenfileirar(self, corpo: bytes, tentativa: int) -> None: ...


class ProcessadorTreinamento:
    def __init__(
        self,
        config: Config,
        repo: RepositorioModelos,
        registro: RegistroProcessados,
        publicador: Publicador,
        treinar: FuncaoTreino = treinar_e_salvar,
    ):
        self._config = config
        self._repo = repo
        self._registro = registro
        self._publicador = publicador
        self._treinar = treinar

    def processar(self, corpo: bytes, tentativa: int = 0) -> Acao:
        try:
            msg = TreinamentoSolicitado.model_validate_json(corpo)
        except ValidationError as exc:
            log.error("mensagem fora do contrato, indo para a DLQ: %s", exc)
            return Acao.DLQ

        mensagem_id = str(msg.id)
        if self._registro.ja_processado(mensagem_id):
            log.info("mensagem %s ja processada, ignorando", mensagem_id)
            return Acao.ACK

        if tentativa == 0:
            self._status(msg, StatusTreinamento.EM_EXECUCAO)

        try:
            caminho = resolver_dataset(self._config.datasets_dir, msg.datasetRef)
            resultado = self._treinar(self._repo, caminho, msg.datasetRef)
        except Exception as exc:
            return self._tratar_falha(msg, corpo, tentativa, exc)

        log.info("solicitacao %s concluida: %s (acuracia %.2f)",
                 msg.solicitacaoId, resultado.versao, resultado.acuracia)
        self._status(msg, StatusTreinamento.CONCLUIDO, modeloVersao=resultado.versao)
        self._registro.marcar(mensagem_id, StatusTreinamento.CONCLUIDO.value)
        return Acao.ACK

    def _tratar_falha(self, msg: TreinamentoSolicitado, corpo: bytes,
                      tentativa: int, exc: Exception) -> Acao:
        if tentativa < self._config.max_tentativas:
            proxima = tentativa + 1
            log.warning("solicitacao %s falhou (%s); nova tentativa %d de %d",
                        msg.solicitacaoId, exc, proxima, self._config.max_tentativas)
            self._publicador.reenfileirar(corpo, proxima)
            return Acao.ACK

        log.error("solicitacao %s falhou apos %d tentativas: %s",
                  msg.solicitacaoId, tentativa, exc)
        self._status(msg, StatusTreinamento.FALHOU, erro=str(exc) or type(exc).__name__)
        self._registro.marcar(str(msg.id), StatusTreinamento.FALHOU.value)
        return Acao.DLQ

    def _status(self, msg: TreinamentoSolicitado, status: StatusTreinamento,
                modeloVersao: str | None = None, erro: str | None = None) -> None:
        self._publicador.publicar_status(
            TreinamentoStatusMensagem(
                id=uuid4(),
                solicitacaoId=msg.solicitacaoId,
                status=status,
                modeloVersao=modeloVersao,
                erro=erro,
            )
        )
