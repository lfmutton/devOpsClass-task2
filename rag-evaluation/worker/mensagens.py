"""Mensagens das filas (contracts/mensagens/avaliacao.*.schema.json)."""

from enum import Enum
from typing import Dict, List, Optional
from uuid import UUID

from pydantic import BaseModel, ConfigDict, Field


class AvaliacaoSolicitada(BaseModel):
    """core -> rag-evaluation. extra=forbid: campo a mais = fora do contrato = DLQ."""

    model_config = ConfigDict(extra="forbid")

    id: UUID
    avaliacaoId: UUID
    traceId: int
    pergunta: str = Field(min_length=1)
    resposta: str = Field(min_length=1)
    contextos: List[str] = Field(min_length=1)
    referencia: str
    solicitadaEm: str


class StatusAvaliacao(str, Enum):
    EM_EXECUCAO = "EM_EXECUCAO"
    CONCLUIDA = "CONCLUIDA"
    FALHOU = "FALHOU"


class AvaliacaoStatusMensagem(BaseModel):
    """rag-evaluation -> core."""

    id: UUID
    avaliacaoId: UUID
    status: StatusAvaliacao
    notas: Optional[Dict[str, Optional[float]]] = None
    erro: Optional[str] = None
