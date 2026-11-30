"""API HTTP do servico de ML."""

from fastapi import FastAPI, Request
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse

from app.config import Config, carregar_config


def _descrever_erros(exc: RequestValidationError) -> str:
    partes = []
    for erro in exc.errors():
        campo = ".".join(str(p) for p in erro["loc"] if p != "body")
        partes.append(f"{campo}: {erro['msg']}" if campo else erro["msg"])
    return "; ".join(partes)


def criar_app(config: Config | None = None) -> FastAPI:
    config = config or carregar_config()
    app = FastAPI(title="ML Service", version="0.1.0")
    app.state.config = config

    # o contrato define 400 com { "erro": "..." } em vez do 422 padrao do FastAPI
    @app.exception_handler(RequestValidationError)
    async def erro_validacao(_: Request, exc: RequestValidationError) -> JSONResponse:
        return JSONResponse(status_code=400, content={"erro": _descrever_erros(exc)})

    @app.get("/health")
    def health() -> dict:
        return {"status": "UP"}

    return app


app = criar_app()
