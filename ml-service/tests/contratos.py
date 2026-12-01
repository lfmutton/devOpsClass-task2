"""Acesso aos JSON Schema de contracts/mensagens/ (exemplos e validacao)."""

import copy
import json
from functools import cache
from pathlib import Path
from uuid import uuid4

from jsonschema import Draft202012Validator

from app.config import BASE_DIR

PASTA_MENSAGENS = BASE_DIR.parent / "contracts" / "mensagens"


@cache
def schema(fila: str) -> dict:
    return json.loads((PASTA_MENSAGENS / f"{fila}.schema.json").read_text(encoding="utf-8"))


def exemplo(fila: str, novo_id: bool = False, **sobrescrever) -> dict:
    """Primeiro exemplo do schema. novo_id=True gera um id unico (evita a idempotencia)."""
    msg = copy.deepcopy(schema(fila)["examples"][0])
    if novo_id:
        msg["id"] = str(uuid4())
    msg.update(sobrescrever)
    return msg


def validar(fila: str, mensagem: dict) -> None:
    validador = Draft202012Validator(schema(fila), format_checker=Draft202012Validator.FORMAT_CHECKER)
    validador.validate(mensagem)
