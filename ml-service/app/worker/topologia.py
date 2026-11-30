"""Filas do RabbitMQ usadas pelo worker.

    treinamento.solicitado ──falha──> treinamento.solicitado.retry.N  (TTL = backoff)
           ^                                     │ (TTL expira)
           └─────────────────────────────────────┘
    treinamento.solicitado ──nack apos N tentativas──> treinamento.solicitado.dlq

    treinamento.status (publicada pelo ml, consumida pelo core) ──> treinamento.status.dlq

Todas as mensagens vao pela exchange padrao (""), com a routing key igual ao
nome da fila. As filas principais tem DLQ configurada pelos argumentos
x-dead-letter-*; o core precisa declarar as mesmas filas com os mesmos
argumentos, senao o RabbitMQ recusa (PRECONDITION_FAILED).
"""

from dataclasses import dataclass


@dataclass(frozen=True)
class Topologia:
    # prefixo usado so nos testes de integracao, para nao mexer nas filas reais
    prefixo: str = ""

    @property
    def solicitado(self) -> str:
        return f"{self.prefixo}treinamento.solicitado"

    @property
    def status(self) -> str:
        return f"{self.prefixo}treinamento.status"

    @staticmethod
    def dlq(fila: str) -> str:
        return f"{fila}.dlq"

    def retry(self, tentativa: int) -> str:
        return f"{self.solicitado}.retry.{tentativa}"

    @staticmethod
    def argumentos_com_dlq(fila: str) -> dict:
        return {
            "x-dead-letter-exchange": "",
            "x-dead-letter-routing-key": Topologia.dlq(fila),
        }

    def declarar(self, canal, max_tentativas: int, backoff_base_segundos: float) -> None:
        for fila in (self.solicitado, self.status):
            canal.queue_declare(queue=self.dlq(fila), durable=True)
            canal.queue_declare(queue=fila, durable=True, arguments=self.argumentos_com_dlq(fila))

        for n in range(1, max_tentativas + 1):
            canal.queue_declare(
                queue=self.retry(n),
                durable=True,
                arguments={
                    "x-message-ttl": int(backoff_base_segundos * 2 ** (n - 1) * 1000),
                    "x-dead-letter-exchange": "",
                    "x-dead-letter-routing-key": self.solicitado,
                },
            )

    def remover(self, canal, max_tentativas: int) -> None:
        filas = [self.solicitado, self.status, self.dlq(self.solicitado), self.dlq(self.status)]
        filas += [self.retry(n) for n in range(1, max_tentativas + 1)]
        for fila in filas:
            canal.queue_delete(queue=fila)
