from pathlib import Path

import pytest

from app.modelo.features import extrair_features
from app.modelo.treino import (
    DatasetInvalido,
    carregar_dataset,
    garantir_modelo_inicial,
    resolver_dataset,
    treinar,
    treinar_e_salvar,
)


def _escrever_csv(caminho: Path, linhas: list[str]) -> Path:
    caminho.write_text("\n".join(linhas) + "\n", encoding="utf-8")
    return caminho


def test_carregar_dataset_de_exemplo(dataset_exemplo):
    X, y = carregar_dataset(dataset_exemplo)
    assert X.shape[0] == len(y) == 600
    assert set(y) == {"INICIANTE", "INTERMEDIARIO", "AVANCADO"}


def test_modelo_aprende_o_dataset_de_exemplo(dataset_exemplo):
    X, y = carregar_dataset(dataset_exemplo)
    modelo, acuracia = treinar(X, y)
    assert acuracia >= 0.8

    baixo = modelo.predict([extrair_features([0, 1, 1, 0])])[0]
    alto = modelo.predict([extrair_features([5, 5, 4, 5])])[0]
    assert baixo == "INICIANTE"
    assert alto == "AVANCADO"


def test_treinar_e_salvar_grava_versao_com_metadados(repo, dataset_exemplo):
    r = treinar_e_salvar(repo, dataset_exemplo, "datasets/avaliacoes.csv")
    assert r.versao == "v1"
    assert repo.versao_atual() == "v1"

    modelo, meta = repo.carregar("v1")
    assert meta["datasetRef"] == "datasets/avaliacoes.csv"
    assert meta["linhas"] == 600
    assert set(meta["classes"]) == {"INICIANTE", "INTERMEDIARIO", "AVANCADO"}
    assert hasattr(modelo, "predict_proba")


def test_garantir_modelo_inicial_so_treina_uma_vez(config, repo):
    assert garantir_modelo_inicial(config, repo) == "v1"
    assert garantir_modelo_inicial(config, repo) == "v1"
    assert repo.listar_versoes() == ["v1"]


def test_resolver_dataset_bloqueia_path_traversal(tmp_path):
    (tmp_path / "datasets").mkdir()
    (tmp_path / "segredo.csv").write_text("x")
    with pytest.raises(DatasetInvalido, match="fora da pasta"):
        resolver_dataset(tmp_path / "datasets", "../segredo.csv")


def test_resolver_dataset_inexistente(tmp_path):
    with pytest.raises(DatasetInvalido, match="nao encontrado"):
        resolver_dataset(tmp_path, "nao-existe.csv")


def test_dataset_sem_coluna_nivel(tmp_path):
    csv = _escrever_csv(tmp_path / "d.csv", ["avaliacao_id,java", "1,3"])
    with pytest.raises(DatasetInvalido, match="nivel"):
        carregar_dataset(csv)


def test_dataset_com_nivel_invalido(tmp_path):
    csv = _escrever_csv(tmp_path / "d.csv", ["nivel,java", "SENIOR,3"])
    with pytest.raises(DatasetInvalido, match="nivel invalido"):
        carregar_dataset(csv)


def test_dataset_com_nota_fora_da_escala(tmp_path):
    csv = _escrever_csv(tmp_path / "d.csv", ["nivel,java", "INICIANTE,9"])
    with pytest.raises(DatasetInvalido, match="fora de 0..5"):
        carregar_dataset(csv)


def test_dataset_pequeno_demais(tmp_path):
    linhas = ["nivel,java"] + ["INICIANTE,1", "AVANCADO,5"] * 5
    csv = _escrever_csv(tmp_path / "d.csv", linhas)
    with pytest.raises(DatasetInvalido, match="minimo"):
        carregar_dataset(csv)
