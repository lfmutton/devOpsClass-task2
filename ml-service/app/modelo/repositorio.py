"""Repositorio de modelos versionado no sistema de arquivos.

Estrutura:
    <raiz>/
      v1/modelo.joblib
      v1/metadados.json
      v2/...
      LATEST            <- nome da versao em uso (ex.: "v2")

A API e o worker compartilham essa pasta (volume no compose). O worker grava
uma versao nova por completo e so depois troca o LATEST, de forma atomica
(os.replace). Assim a API nunca le um modelo pela metade.
"""

import json
import os
import re
import tempfile
from datetime import datetime, timezone
from pathlib import Path
from typing import Any

import joblib

_PADRAO_VERSAO = re.compile(r"^v(\d+)$")
ARQUIVO_LATEST = "LATEST"
ARQUIVO_MODELO = "modelo.joblib"
ARQUIVO_METADADOS = "metadados.json"


class VersaoNaoEncontrada(Exception):
    pass


def _numero(versao: str) -> int:
    m = _PADRAO_VERSAO.match(versao)
    if not m:
        raise ValueError(f"versao invalida: {versao!r}")
    return int(m.group(1))


class RepositorioModelos:
    def __init__(self, raiz: Path):
        self.raiz = Path(raiz)

    @property
    def caminho_latest(self) -> Path:
        return self.raiz / ARQUIVO_LATEST

    def listar_versoes(self) -> list[str]:
        if not self.raiz.exists():
            return []
        versoes = [
            p.name for p in self.raiz.iterdir()
            if p.is_dir() and _PADRAO_VERSAO.match(p.name)
        ]
        return sorted(versoes, key=_numero)

    def versao_atual(self) -> str | None:
        try:
            versao = self.caminho_latest.read_text(encoding="utf-8").strip()
        except FileNotFoundError:
            return None
        return versao or None

    def salvar(self, modelo: Any, metadados: dict) -> str:
        """Grava uma nova versao e a torna a atual. Devolve o nome da versao."""
        self.raiz.mkdir(parents=True, exist_ok=True)
        pasta, versao = self._reservar_pasta()

        joblib.dump(modelo, pasta / ARQUIVO_MODELO)
        meta = {
            **metadados,
            "versao": versao,
            "criadoEm": datetime.now(timezone.utc).isoformat(),
        }
        (pasta / ARQUIVO_METADADOS).write_text(
            json.dumps(meta, ensure_ascii=False, indent=2), encoding="utf-8"
        )

        self._publicar(versao)
        return versao

    def carregar(self, versao: str) -> tuple[Any, dict]:
        pasta = self.raiz / versao
        try:
            modelo = joblib.load(pasta / ARQUIVO_MODELO)
            meta = json.loads((pasta / ARQUIVO_METADADOS).read_text(encoding="utf-8"))
        except FileNotFoundError as exc:
            raise VersaoNaoEncontrada(versao) from exc
        return modelo, meta

    # ---------- internos ----------

    def _reservar_pasta(self) -> tuple[Path, str]:
        # mkdir falha se a pasta ja existe: dois processos salvando ao mesmo
        # tempo nunca ficam com a mesma versao.
        while True:
            versoes = self.listar_versoes()
            proximo = (_numero(versoes[-1]) + 1) if versoes else 1
            versao = f"v{proximo}"
            pasta = self.raiz / versao
            try:
                pasta.mkdir()
                return pasta, versao
            except FileExistsError:
                continue

    def _publicar(self, versao: str) -> None:
        atual = self.versao_atual()
        # nao volta para uma versao mais antiga se outro treino terminou antes
        if atual is not None and _numero(atual) > _numero(versao):
            return
        fd, tmp = tempfile.mkstemp(dir=self.raiz, prefix=".latest-")
        try:
            with os.fdopen(fd, "w", encoding="utf-8") as f:
                f.write(versao)
            os.replace(tmp, self.caminho_latest)
        except BaseException:
            Path(tmp).unlink(missing_ok=True)
            raise
