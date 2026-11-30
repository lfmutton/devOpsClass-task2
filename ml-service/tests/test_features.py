import numpy as np
import pytest

from app.modelo.features import NOMES_FEATURES, extrair_features


def test_features_de_uma_avaliacao():
    f = dict(zip(NOMES_FEATURES, extrair_features([4, 2, 5, 1])))
    assert f["media"] == pytest.approx(3.0)
    assert f["minimo"] == 1
    assert f["maximo"] == 5
    assert f["prop_altas"] == pytest.approx(0.5)
    assert f["prop_baixas"] == pytest.approx(0.25)
    assert f["quantidade"] == 4


def test_tamanho_fixo_independe_da_quantidade_de_respostas():
    assert extrair_features([3]).shape == extrair_features([1, 2, 3, 4, 5]).shape
    assert len(extrair_features([3])) == len(NOMES_FEATURES)


def test_sem_respostas_da_erro():
    with pytest.raises(ValueError):
        extrair_features([])


def test_resposta_unica_tem_desvio_zero():
    assert extrair_features([3])[NOMES_FEATURES.index("desvio")] == 0
    assert not np.isnan(extrair_features([3])).any()
