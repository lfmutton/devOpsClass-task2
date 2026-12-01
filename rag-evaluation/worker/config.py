"""Configuracao do worker, toda por variavel de ambiente (como o ml-service)."""

import os
from dataclasses import dataclass
from pathlib import Path


@dataclass(frozen=True)
class Config:
    rabbitmq_host: str
    rabbitmq_port: int
    rabbitmq_user: str
    rabbitmq_password: str
    # retry so para 429/5xx/timeout do Gemini; esperas de 30 s, 60 s e 120 s
    max_tentativas: int
    backoff_base_segundos: float
    data_dir: Path


def carregar_config() -> Config:
    return Config(
        rabbitmq_host=os.getenv("RABBITMQ_HOST", "localhost"),
        rabbitmq_port=int(os.getenv("RABBITMQ_PORT", "5672")),
        rabbitmq_user=os.getenv("RABBITMQ_USER", "guest"),
        rabbitmq_password=os.getenv("RABBITMQ_PASSWORD", "guest"),
        max_tentativas=int(os.getenv("MAX_TENTATIVAS", "3")),
        backoff_base_segundos=float(os.getenv("BACKOFF_BASE_SEGUNDOS", "30")),
        data_dir=Path(os.getenv("DATA_DIR", str(Path(__file__).resolve().parent.parent / "data"))),
    )
