"""Teste de carga do RNF01: 95% das classificacoes em ate 2 s com 300 usuarios.

As configuracoes do RNF01 (300 usuarios, 2 min, headless) estao em rnf01.conf.
Na pasta loadtest/:
    locust --config rnf01.conf                          # contra http://localhost:8000
    locust --config rnf01.conf --host http://outro:8000

No fim, o processo sai com codigo 1 se o RNF01 nao for atendido.
Limites configuraveis: RNF01_P95_MS (padrao 2000) e RNF01_MAX_FALHAS (padrao 0.01).

Tambem e mostrada (sem reprovar) a fracao de respostas acima do timeout do
ClassificacaoClient do core (TIMEOUT_CORE_MS, padrao 1500): acima disso o core
desiste, usa o fallback e conta falha no circuit breaker.
"""

import os
import random

from locust import HttpUser, between, events, task

COMPETENCIAS = ["java", "sql", "python", "cloud", "devops", "testes", "arquitetura", "comunicacao"]
LIMITE_P95_MS = float(os.getenv("RNF01_P95_MS", "2000"))
LIMITE_FALHAS = float(os.getenv("RNF01_MAX_FALHAS", "0.01"))
# plataforma.ml.timeout do core (application.properties)
TIMEOUT_CORE_MS = float(os.getenv("TIMEOUT_CORE_MS", "1500"))


def _avaliacao_aleatoria() -> dict:
    competencias = random.sample(COMPETENCIAS, k=random.randint(2, len(COMPETENCIAS)))
    return {
        "colaboradorId": random.randint(1, 10_000),
        "respostas": [{"competencia": c, "valor": random.randint(0, 5)} for c in competencias],
    }


class Colaborador(HttpUser):
    # cada usuario faz ~1 requisicao por segundo
    wait_time = between(0.5, 1.5)

    @task
    def classificar(self):
        with self.client.post("/classificacoes", json=_avaliacao_aleatoria(),
                              name="POST /classificacoes", catch_response=True) as resp:
            if resp.status_code != 200:
                resp.failure(f"status {resp.status_code}: {resp.text[:200]}")
                return
            corpo = resp.json()
            if corpo.get("nivel") not in {"INICIANTE", "INTERMEDIARIO", "AVANCADO"}:
                resp.failure(f"resposta fora do contrato: {corpo}")


@events.quitting.add_listener
def verificar_rnf01(environment, **_):
    total = environment.stats.total
    if total.num_requests == 0:
        print("RNF01: nenhuma requisicao feita")
        environment.process_exit_code = 1
        return

    p95 = total.get_response_time_percentile(0.95)
    falhas = total.fail_ratio
    ok = p95 <= LIMITE_P95_MS and falhas <= LIMITE_FALHAS

    print(
        f"\nRNF01 {'ATENDIDO' if ok else 'NAO ATENDIDO'}: "
        f"{total.num_requests} requisicoes, p95 = {p95:.0f} ms (limite {LIMITE_P95_MS:.0f}), "
        f"falhas = {falhas:.2%} (limite {LIMITE_FALHAS:.0%}), "
        f"{getattr(environment.parsed_options, 'num_users', '?')} usuarios"
    )
    # response_times agrupa os tempos arredondados (ms -> quantidade); valor aproximado
    acima = sum(n for ms, n in total.response_times.items() if ms > TIMEOUT_CORE_MS)
    print(
        f"Acima do timeout do core ({TIMEOUT_CORE_MS:.0f} ms): "
        f"{acima / total.num_requests:.2%} das requisicoes viram fallback no core"
    )
    environment.process_exit_code = 0 if ok else 1
