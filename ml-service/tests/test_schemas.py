import pytest
from pydantic import ValidationError

from app.schemas import (
    ClassificacaoRequest,
    ClassificacaoResponse,
    TreinamentoSolicitado,
)


def test_request_valido_do_contrato():
    req = ClassificacaoRequest.model_validate(
        {
            "colaboradorId": 42,
            "respostas": [
                {"competencia": "java", "valor": 4},
                {"competencia": "sql", "valor": 2},
            ],
        }
    )
    assert req.colaboradorId == 42
    assert len(req.respostas) == 2


@pytest.mark.parametrize("valor", [-1, 6])
def test_valor_fora_da_escala_0_a_5(valor):
    with pytest.raises(ValidationError):
        ClassificacaoRequest.model_validate(
            {"colaboradorId": 1, "respostas": [{"competencia": "java", "valor": valor}]}
        )


def test_respostas_vazias_sao_rejeitadas():
    with pytest.raises(ValidationError):
        ClassificacaoRequest.model_validate({"colaboradorId": 1, "respostas": []})


def test_nivel_fora_do_enum_e_rejeitado():
    with pytest.raises(ValidationError):
        ClassificacaoResponse.model_validate(
            {"nivel": "SENIOR", "confianca": 0.5, "modeloVersao": "v1"}
        )


def test_mensagem_solicitado_rejeita_campo_extra():
    with pytest.raises(ValidationError):
        TreinamentoSolicitado.model_validate(
            {
                "id": "3f1c2a9e-8b7d-4c1a-9e2f-1a2b3c4d5e6f",
                "solicitacaoId": 10,
                "datasetRef": "datasets/avaliacoes.csv",
                "solicitadoEm": "2026-11-28T14:00:00Z",
                "extra": True,
            }
        )
