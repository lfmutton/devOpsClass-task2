"""Transforma as respostas de uma avaliacao em um vetor de features.

As competencias avaliadas variam de uma avaliacao para outra, entao o modelo
nao olha o nome da competencia: usa estatisticas das notas (0 a 5).
"""

from collections.abc import Sequence

import numpy as np

NOMES_FEATURES = [
    "media",
    "minimo",
    "maximo",
    "desvio",
    "prop_altas",   # fracao de notas >= 4
    "prop_baixas",  # fracao de notas <= 1
    "quantidade",
]


def extrair_features(valores: Sequence[float]) -> np.ndarray:
    if len(valores) == 0:
        raise ValueError("a avaliacao precisa ter pelo menos uma resposta")
    v = np.asarray(valores, dtype=float)
    return np.array(
        [
            v.mean(),
            v.min(),
            v.max(),
            v.std(),
            np.mean(v >= 4),
            np.mean(v <= 1),
            float(len(v)),
        ]
    )


def matriz_features(avaliacoes: Sequence[Sequence[float]]) -> np.ndarray:
    return np.vstack([extrair_features(a) for a in avaliacoes])
