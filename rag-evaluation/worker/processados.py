"""Registro dos `id` de mensagens ja processadas (idempotencia), como no worker do ml.

O outbox do core entrega "pelo menos uma vez": a mesma mensagem pode chegar de novo.
Fica num SQLite no volume de dados (DATA_DIR), entao sobrevive a reinicios.
Uma mensagem so e marcada quando chega ao fim (CONCLUIDA ou FALHOU).
"""

import sqlite3
import threading
from datetime import datetime, timezone
from pathlib import Path

NOME_ARQUIVO = "processados.sqlite3"


class RegistroProcessados:
    def __init__(self, caminho: Path):
        caminho = Path(caminho)
        caminho.parent.mkdir(parents=True, exist_ok=True)
        self._lock = threading.Lock()
        self._con = sqlite3.connect(caminho, check_same_thread=False)
        self._con.execute(
            "CREATE TABLE IF NOT EXISTS processados ("
            " id TEXT PRIMARY KEY,"
            " resultado TEXT NOT NULL,"
            " processado_em TEXT NOT NULL)"
        )
        self._con.commit()

    @classmethod
    def no_diretorio(cls, data_dir: Path) -> "RegistroProcessados":
        return cls(Path(data_dir) / NOME_ARQUIVO)

    def ja_processado(self, mensagem_id: str) -> bool:
        with self._lock:
            linha = self._con.execute("SELECT 1 FROM processados WHERE id = ?", (mensagem_id,)).fetchone()
        return linha is not None

    def marcar(self, mensagem_id: str, resultado: str) -> None:
        with self._lock:
            self._con.execute(
                "INSERT OR IGNORE INTO processados (id, resultado, processado_em) VALUES (?, ?, ?)",
                (mensagem_id, resultado, datetime.now(timezone.utc).isoformat()),
            )
            self._con.commit()

    def fechar(self) -> None:
        self._con.close()
