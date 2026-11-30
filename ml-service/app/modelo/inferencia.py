"""Inferencia com recarga automatica do modelo (sem reiniciar a API).

A cada requisicao o carregador faz um `stat` no arquivo LATEST do repositorio.
So quando ele muda (o worker publicou uma versao nova) o modelo e lido de novo
do disco. A troca e feita com uma unica atribuicao, entao requisicoes em
andamento continuam com o modelo antigo e as novas ja usam o novo.
"""

import logging
import os
import threading
from collections.abc import Sequence
from typing import Any

import numpy as np

from app.modelo.features import extrair_features
from app.modelo.repositorio import RepositorioModelos

log = logging.getLogger(__name__)


class ModeloIndisponivel(Exception):
    pass


class CarregadorModelo:
    def __init__(self, repo: RepositorioModelos):
        self._repo = repo
        self._lock = threading.Lock()
        self._assinatura: tuple | None = None
        # (modelo, versao) trocados juntos
        self._atual: tuple[Any, str] | None = None

    def atualizar(self) -> None:
        """Recarrega o modelo se o LATEST mudou desde a ultima verificacao."""
        assinatura = self._assinatura_latest()
        if assinatura != self._assinatura:
            with self._lock:
                if assinatura != self._assinatura:
                    self._recarregar(assinatura)

    def obter(self) -> tuple[Any, str]:
        self.atualizar()
        atual = self._atual
        if atual is None:
            raise ModeloIndisponivel("modelo nao carregado")
        return atual

    def versao_em_uso(self) -> str | None:
        """Versao que a proxima classificacao vai usar (confere o LATEST antes)."""
        self.atualizar()
        return self.versao

    @property
    def versao(self) -> str | None:
        return self._atual[1] if self._atual else None

    def _assinatura_latest(self) -> tuple | None:
        try:
            st = os.stat(self._repo.caminho_latest)
        except FileNotFoundError:
            return None
        return (st.st_mtime_ns, st.st_size, st.st_ino)

    def _recarregar(self, assinatura: tuple | None) -> None:
        # a assinatura e atualizada mesmo se der erro, para nao tentar ler o
        # disco em toda requisicao; a proxima versao publicada tenta de novo.
        self._assinatura = assinatura
        versao = self._repo.versao_atual()
        if versao is None or (self._atual and self._atual[1] == versao):
            return
        try:
            modelo, _ = self._repo.carregar(versao)
        except Exception:
            log.exception("falha ao carregar o modelo %s; mantendo %s", versao, self.versao)
            return
        anterior = self.versao
        self._atual = (modelo, versao)
        log.info("modelo carregado: %s (anterior: %s)", versao, anterior)


def classificar(modelo: Any, valores: Sequence[float]) -> tuple[str, float]:
    """Devolve (nivel, confianca) para as notas de uma avaliacao."""
    proba = modelo.predict_proba([extrair_features(valores)])[0]
    i = int(np.argmax(proba))
    return str(modelo.classes_[i]), round(float(proba[i]), 4)
