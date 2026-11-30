"""Treino do modelo de classificacao de nivel.

Formato do dataset (CSV):
    avaliacao_id,nivel,java,sql,python,...
    1,INICIANTE,1,,0,...

- `nivel` e o rotulo (INICIANTE | INTERMEDIARIO | AVANCADO);
- cada coluna restante (exceto avaliacao_id) e uma competencia com nota 0..5;
- celula vazia = competencia nao avaliada.

Uso pela linha de comando (treina e salva uma nova versao):
    python -m app.modelo.treino [--dataset datasets/avaliacoes.csv]
"""

import argparse
import csv
from dataclasses import dataclass
from pathlib import Path

import numpy as np
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import accuracy_score
from sklearn.model_selection import train_test_split
from sklearn.pipeline import Pipeline, make_pipeline
from sklearn.preprocessing import StandardScaler

from app.config import Config, carregar_config
from app.modelo.features import NOMES_FEATURES, matriz_features
from app.modelo.repositorio import RepositorioModelos
from app.schemas import Nivel

MIN_LINHAS = 30
_COLUNAS_IGNORADAS = {"avaliacao_id", "nivel"}
_NIVEIS_VALIDOS = {n.value for n in Nivel}


class DatasetInvalido(Exception):
    pass


@dataclass
class ResultadoTreino:
    versao: str
    acuracia: float
    linhas: int


def resolver_dataset(datasets_dir: Path, dataset_ref: str) -> Path:
    """Resolve o datasetRef dentro de datasets_dir, sem permitir sair dela."""
    base = Path(datasets_dir).resolve()
    caminho = (base / dataset_ref).resolve()
    if not caminho.is_relative_to(base):
        raise DatasetInvalido(f"datasetRef fora da pasta permitida: {dataset_ref}")
    if not caminho.is_file():
        raise DatasetInvalido(f"dataset nao encontrado: {dataset_ref}")
    return caminho


def carregar_dataset(caminho: Path) -> tuple[np.ndarray, np.ndarray]:
    avaliacoes: list[list[int]] = []
    rotulos: list[str] = []

    with open(caminho, newline="", encoding="utf-8") as f:
        leitor = csv.DictReader(f)
        if not leitor.fieldnames or "nivel" not in leitor.fieldnames:
            raise DatasetInvalido("o dataset precisa da coluna 'nivel'")
        competencias = [c for c in leitor.fieldnames if c not in _COLUNAS_IGNORADAS]
        if not competencias:
            raise DatasetInvalido("o dataset nao tem colunas de competencia")

        for num_linha, linha in enumerate(leitor, start=2):
            nivel = (linha.get("nivel") or "").strip()
            if nivel not in _NIVEIS_VALIDOS:
                raise DatasetInvalido(f"linha {num_linha}: nivel invalido {nivel!r}")
            valores = []
            for c in competencias:
                bruto = (linha.get(c) or "").strip()
                if not bruto:
                    continue
                try:
                    valor = int(bruto)
                except ValueError:
                    raise DatasetInvalido(f"linha {num_linha}: nota invalida em {c!r}") from None
                if not 0 <= valor <= 5:
                    raise DatasetInvalido(f"linha {num_linha}: nota fora de 0..5 em {c!r}")
                valores.append(valor)
            if not valores:
                raise DatasetInvalido(f"linha {num_linha}: nenhuma competencia avaliada")
            avaliacoes.append(valores)
            rotulos.append(nivel)

    if len(rotulos) < MIN_LINHAS:
        raise DatasetInvalido(f"dataset com {len(rotulos)} linhas; minimo {MIN_LINHAS}")
    if len(set(rotulos)) < 2:
        raise DatasetInvalido("o dataset precisa de pelo menos 2 niveis diferentes")

    return matriz_features(avaliacoes), np.array(rotulos)


def treinar(X: np.ndarray, y: np.ndarray) -> tuple[Pipeline, float]:
    """Mede a acuracia em 20% separado e depois treina com tudo."""
    X_tr, X_te, y_tr, y_te = train_test_split(
        X, y, test_size=0.2, random_state=42, stratify=y
    )
    avaliacao = _novo_modelo().fit(X_tr, y_tr)
    acuracia = float(accuracy_score(y_te, avaliacao.predict(X_te)))
    return _novo_modelo().fit(X, y), acuracia


def treinar_e_salvar(
    repo: RepositorioModelos, caminho_dataset: Path, dataset_ref: str
) -> ResultadoTreino:
    X, y = carregar_dataset(caminho_dataset)
    modelo, acuracia = treinar(X, y)
    versao = repo.salvar(
        modelo,
        {
            "datasetRef": dataset_ref,
            "linhas": int(len(y)),
            "acuracia": round(acuracia, 4),
            "features": NOMES_FEATURES,
            "classes": [str(c) for c in modelo.classes_],
        },
    )
    return ResultadoTreino(versao=versao, acuracia=acuracia, linhas=int(len(y)))


def garantir_modelo_inicial(config: Config, repo: RepositorioModelos) -> str:
    """Treina a primeira versao se o repositorio ainda nao tiver nenhuma."""
    atual = repo.versao_atual()
    if atual is not None:
        return atual
    caminho = resolver_dataset(config.datasets_dir, config.dataset_inicial)
    return treinar_e_salvar(repo, caminho, config.dataset_inicial).versao


def _novo_modelo() -> Pipeline:
    return make_pipeline(StandardScaler(), LogisticRegression(max_iter=1000))


def main() -> None:
    config = carregar_config()
    parser = argparse.ArgumentParser(description="Treina e salva uma nova versao do modelo")
    parser.add_argument("--dataset", default=config.dataset_inicial,
                        help="caminho relativo a DATASETS_DIR")
    args = parser.parse_args()

    repo = RepositorioModelos(config.modelos_dir)
    caminho = resolver_dataset(config.datasets_dir, args.dataset)
    r = treinar_e_salvar(repo, caminho, args.dataset)
    print(f"versao {r.versao} salva em {config.modelos_dir} "
          f"({r.linhas} linhas, acuracia {r.acuracia:.2%})")


if __name__ == "__main__":
    main()
