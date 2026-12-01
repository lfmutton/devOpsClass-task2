"""Metricas do script de avaliacao do catalogo (sem chamar o core nem o Gemini)."""
import pytest

import avaliar_catalogo as av


def test_consulta_igual_a_do_core():
    pedido = {"nivel": "INICIANTE", "competencias": ["java", "sql"]}

    assert av.consulta(pedido) == "Nivel INICIANTE. Competencias: java, sql"


def test_titulos_recuperados_le_so_os_cursos_dos_contextos():
    contextos = [
        "Curso: SQL Basico. Conteudo: SELECT, WHERE",
        "Curso: APIs REST: Design e Boas Praticas. Conteudo: verbos HTTP",
        "Documento: Ementa SQL Basico. Trecho: Nivel iniciante",
    ]

    assert av.titulos_recuperados(contextos) == ["SQL Basico", "APIs REST: Design e Boas Praticas"]


def test_acerto_no_primeiro_e_recall_da_busca():
    m = av.metricas(["SQL Basico"], ["SQL Basico", "SQL Avancado"], ["SQL Avancado", "SQL Basico", "Git"])

    assert m == {"acerto_1": True, "acerto_qualquer": True, "recall_busca": 1.0}


def test_esperado_em_segundo_conta_so_no_acerto_qualquer():
    m = av.metricas(["Lideranca"], ["Comunicacao", "Lideranca"], ["Comunicacao", "Lideranca"])

    assert m["acerto_1"] is False
    assert m["acerto_qualquer"] is True


def test_recall_parcial_quando_a_busca_nao_traz_todos_os_esperados():
    m = av.metricas(["A", "B"], ["A"], ["A", "C"])

    assert m["recall_busca"] == 0.5


@pytest.mark.parametrize("recomendados, esperado", [([], True), (["Algum"], False)])
def test_sem_esperados_acerta_so_se_nao_recomendar_nada(recomendados, esperado):
    m = av.metricas([], recomendados, ["Algum"])

    assert m["acerto_1"] is esperado
    assert m["recall_busca"] is None


def test_resumo_faz_a_media_ignorando_o_que_nao_se_aplica():
    resultados = [
        {"acerto_1": True, "acerto_qualquer": True, "recall_busca": 1.0, "notas": {"faithfulness": 1.0}},
        {"acerto_1": False, "acerto_qualquer": True, "recall_busca": 0.5, "notas": {"faithfulness": 0.5}},
        {"acerto_1": True, "acerto_qualquer": True, "recall_busca": None},
    ]

    r = av.resumo(resultados)

    assert r["pedidos"] == 3
    assert r["acerto_1"] == pytest.approx(0.667, abs=0.001)
    assert r["recall_busca"] == 0.75
    assert r["faithfulness"] == 0.75
    assert r["answer_relevancy"] is None


class CoreFalso:
    """Devolve os jobs da lista, um por chamada (sem rede)."""

    def __init__(self, *jobs):
        self.jobs, self.chamadas = list(jobs), 0

    def avaliar_ragas(self, trace_id):
        self.chamadas += 1
        return self.jobs.pop(0)


def test_ragas_tenta_de_novo_quando_o_juiz_falha(monkeypatch):
    monkeypatch.setattr(av.time, "sleep", lambda s: None)
    core = CoreFalso({"status": "FALHOU", "erro": "TimeoutError: "},
                     {"status": "CONCLUIDA", "notas": {"faithfulness": 1.0}})

    r = av.ragas_com_nova_tentativa(core, 7, pausa_ragas=0)

    assert core.chamadas == 2
    assert r["ragas_status"] == "CONCLUIDA"
    assert r["notas"] == {"faithfulness": 1.0}


def test_falha_do_ragas_aparece_com_o_motivo_e_conta_no_resumo(monkeypatch):
    monkeypatch.setattr(av.time, "sleep", lambda s: None)
    core = CoreFalso({"status": "FALHOU", "erro": "ResourceExhausted: 429"},
                     {"status": "FALHOU", "erro": "ResourceExhausted: 429"})
    r = {"nivel": "INICIANTE", "competencias": ["sql"], "recomendados": ["SQL Basico"],
         "acerto_1": True, "acerto_qualquer": True, "recall_busca": 1.0,
         **av.ragas_com_nova_tentativa(core, 7, pausa_ragas=0)}

    assert "RAGAS falhou: ResourceExhausted: 429" in av.linha(r)
    assert av.resumo([r])["ragas_falhas"] == 1
    assert av.resumo([r])["faithfulness"] is None
