"""API HTTP do servico de ML."""

import logging
from contextlib import asynccontextmanager

from fastapi import FastAPI, Request
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse

from app.config import Config, carregar_config
from app.modelo.inferencia import CarregadorModelo, ModeloIndisponivel, classificar
from app.modelo.repositorio import RepositorioModelos
from app.modelo.treino import garantir_modelo_inicial
from app.schemas import ClassificacaoRequest, ClassificacaoResponse, Erro

log = logging.getLogger(__name__)


def _descrever_erros(exc: RequestValidationError) -> str:
    partes = []
    for erro in exc.errors():
        campo = ".".join(str(p) for p in erro["loc"] if p != "body")
        partes.append(f"{campo}: {erro['msg']}" if campo else erro["msg"])
    return "; ".join(partes)


def criar_app(config: Config | None = None) -> FastAPI:
    config = config or carregar_config()
    repo = RepositorioModelos(config.modelos_dir)
    carregador = CarregadorModelo(repo)

    @asynccontextmanager
    async def lifespan(_: FastAPI):
        if config.treinar_modelo_inicial:
            try:
                versao = garantir_modelo_inicial(config, repo)
                log.info("modelo disponivel: %s", versao)
            except Exception:
                # a API sobe mesmo assim e responde 503 ate existir um modelo
                log.exception("nao foi possivel treinar o modelo inicial")
        yield

    app = FastAPI(title="ML Service", version="0.1.0", lifespan=lifespan)
    app.state.config = config
    app.state.carregador = carregador

    # o contrato define 400 com { "erro": "..." } em vez do 422 padrao do FastAPI
    @app.exception_handler(RequestValidationError)
    async def erro_validacao(_: Request, exc: RequestValidationError) -> JSONResponse:
        return JSONResponse(status_code=400, content={"erro": _descrever_erros(exc)})

    @app.exception_handler(ModeloIndisponivel)
    async def modelo_indisponivel(_: Request, exc: ModeloIndisponivel) -> JSONResponse:
        return JSONResponse(status_code=503, content={"erro": str(exc)})

    @app.get("/health")
    def health() -> dict:
        return {"status": "UP", "modeloVersao": carregador.versao_em_uso()}

    @app.post(
        "/classificacoes",
        response_model=ClassificacaoResponse,
        responses={400: {"model": Erro}, 503: {"model": Erro}},
    )
    def classificar_colaborador(req: ClassificacaoRequest) -> ClassificacaoResponse:
        modelo, versao = carregador.obter()
        nivel, confianca = classificar(modelo, [r.valor for r in req.respostas])
        return ClassificacaoResponse(nivel=nivel, confianca=confianca, modeloVersao=versao)

    return app


app = criar_app()
