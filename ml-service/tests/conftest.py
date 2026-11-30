from dataclasses import replace
from pathlib import Path

import pytest

from app.config import BASE_DIR, carregar_config
from app.modelo.repositorio import RepositorioModelos


@pytest.fixture
def config(tmp_path: Path):
    """Config apontando para um repositorio de modelos temporario."""
    return replace(
        carregar_config(),
        modelos_dir=tmp_path / "modelos",
        datasets_dir=BASE_DIR,
        dataset_inicial="datasets/avaliacoes.csv",
    )


@pytest.fixture
def repo(config) -> RepositorioModelos:
    return RepositorioModelos(config.modelos_dir)


@pytest.fixture
def dataset_exemplo() -> Path:
    return BASE_DIR / "datasets" / "avaliacoes.csv"
