import pytest

from app.modelo.repositorio import RepositorioModelos, VersaoNaoEncontrada


def test_repositorio_vazio(repo):
    assert repo.versao_atual() is None
    assert repo.listar_versoes() == []


def test_salvar_cria_versoes_sequenciais_e_atualiza_latest(repo):
    assert repo.salvar({"pesos": 1}, {"origem": "a"}) == "v1"
    assert repo.salvar({"pesos": 2}, {"origem": "b"}) == "v2"

    assert repo.listar_versoes() == ["v1", "v2"]
    assert repo.versao_atual() == "v2"


def test_carregar_devolve_modelo_e_metadados(repo):
    versao = repo.salvar({"pesos": [1, 2, 3]}, {"acuracia": 0.9})
    modelo, meta = repo.carregar(versao)
    assert modelo == {"pesos": [1, 2, 3]}
    assert meta["versao"] == versao
    assert meta["acuracia"] == 0.9
    assert "criadoEm" in meta


def test_versoes_ordenadas_numericamente(repo):
    for i in range(11):
        repo.salvar({"i": i}, {})
    assert repo.listar_versoes()[-2:] == ["v10", "v11"]
    assert repo.versao_atual() == "v11"


def test_latest_nao_regride_para_versao_antiga(repo):
    repo.salvar({}, {})            # v1
    repo.salvar({}, {})            # v2
    repo._publicar("v1")           # um treino mais lento terminando depois
    assert repo.versao_atual() == "v2"


def test_carregar_versao_inexistente(repo):
    with pytest.raises(VersaoNaoEncontrada):
        repo.carregar("v99")


def test_pasta_reservada_sem_modelo_nao_vira_atual(tmp_path):
    repo = RepositorioModelos(tmp_path)
    (tmp_path / "v1").mkdir()      # simula um treino que caiu no meio
    assert repo.versao_atual() is None
    assert repo.salvar({}, {}) == "v2"
    assert repo.versao_atual() == "v2"
