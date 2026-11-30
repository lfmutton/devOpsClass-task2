"""Configuracao do servico, lida das variaveis de ambiente."""

import os
from dataclasses import dataclass
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent.parent


@dataclass(frozen=True)
class Config:
    # repositorio de modelos (compartilhado entre a API e o worker)
    modelos_dir: Path
    # pasta base onde o datasetRef das mensagens e resolvido
    datasets_dir: Path
    # dataset usado para treinar a primeira versao quando o repositorio esta vazio
    dataset_inicial: str
    # a API treina a v1 ao subir se o repositorio estiver vazio
    treinar_modelo_inicial: bool

    rabbitmq_host: str
    rabbitmq_port: int
    rabbitmq_user: str
    rabbitmq_password: str

    # novas tentativas antes de mandar a mensagem para a DLQ
    max_tentativas: int
    # espera da tentativa n = backoff_base_segundos * 2^(n-1)
    backoff_base_segundos: float


def carregar_config() -> Config:
    return Config(
        modelos_dir=Path(os.getenv("MODELOS_DIR", str(BASE_DIR / "modelos"))),
        datasets_dir=Path(os.getenv("DATASETS_DIR", str(BASE_DIR))),
        dataset_inicial=os.getenv("DATASET_INICIAL", "datasets/avaliacoes.csv"),
        treinar_modelo_inicial=os.getenv("TREINAR_MODELO_INICIAL", "true").lower() == "true",
        rabbitmq_host=os.getenv("RABBITMQ_HOST", "localhost"),
        rabbitmq_port=int(os.getenv("RABBITMQ_PORT", "5672")),
        rabbitmq_user=os.getenv("RABBITMQ_USER", "guest"),
        rabbitmq_password=os.getenv("RABBITMQ_PASSWORD", "guest"),
        max_tentativas=int(os.getenv("MAX_TENTATIVAS", "3")),
        backoff_base_segundos=float(os.getenv("BACKOFF_BASE_SEGUNDOS", "2")),
    )
