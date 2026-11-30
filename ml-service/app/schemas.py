"""Modelos de entrada e saida, espelhando contracts/ml-api.yaml e contracts/mensagens/."""

from datetime import datetime
from enum import Enum
from typing import Optional
from uuid import UUID

from pydantic import BaseModel, ConfigDict, Field


class Nivel(str, Enum):
    INICIANTE = "INICIANTE"
    INTERMEDIARIO = "INTERMEDIARIO"
    AVANCADO = "AVANCADO"


# ---------- REST: POST /classificacoes ----------

class Resposta(BaseModel):
    competencia: str = Field(min_length=1)
    valor: int = Field(ge=0, le=5)


class ClassificacaoRequest(BaseModel):
    colaboradorId: int
    respostas: list[Resposta] = Field(min_length=1)


class ClassificacaoResponse(BaseModel):
    nivel: Nivel
    confianca: float = Field(ge=0, le=1)
    modeloVersao: str


class Erro(BaseModel):
    erro: str


# ---------- Filas do RabbitMQ ----------

class StatusTreinamento(str, Enum):
    EM_EXECUCAO = "EM_EXECUCAO"
    CONCLUIDO = "CONCLUIDO"
    FALHOU = "FALHOU"


class TreinamentoSolicitado(BaseModel):
    """treinamento.solicitado (core -> ml)."""

    model_config = ConfigDict(extra="forbid")

    id: UUID
    solicitacaoId: int
    datasetRef: str = Field(min_length=1)
    solicitadoEm: datetime


class TreinamentoStatusMensagem(BaseModel):
    """treinamento.status (ml -> core)."""

    model_config = ConfigDict(extra="forbid")

    id: UUID
    solicitacaoId: int
    status: StatusTreinamento
    modeloVersao: Optional[str] = None
    erro: Optional[str] = None
