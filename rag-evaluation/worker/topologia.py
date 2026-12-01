"""Filas do RabbitMQ usadas pelo worker de avaliacao (mesmo desenho do worker do ml).

    avaliacao.solicitada ──429/5xx/timeout──> avaliacao.solicitada.retry.N  (TTL = backoff)
           ^                                          │ (TTL expira)
           └──────────────────────────────────────────┘
    avaliacao.solicitada ──nack (falha definitiva ou ultima tentativa)──> avaliacao.solicitada.dlq

    avaliacao.status (publicada aqui, consumida pelo core) ──> avaliacao.status.dlq

Tudo pela exchange padrao (""), routing key = nome da fila. O core declara as filas
principais com os MESMOS argumentos (FilasAvaliacao.java), senao o RabbitMQ recusa
(PRECONDITION_FAILED). As filas de retry sao so daqui.
"""

from dataclasses import dataclass


@dataclass(frozen=True)
class Topologia:
    # prefixo usado so nos testes, para nao mexer nas filas reais
    prefixo: str = ""

    @property
    def solicitada(self) -> str:
        return f"{self.prefixo}avaliacao.solicitada"

    @property
    def status(self) -> str:
        return f"{self.prefixo}avaliacao.status"

    @staticmethod
    def dlq(fila: str) -> str:
        return f"{fila}.dlq"

    def retry(self, tentativa: int) -> str:
        return f"{self.solicitada}.retry.{tentativa}"

    @staticmethod
    def argumentos_com_dlq(fila: str) -> dict:
        return {
            "x-dead-letter-exchange": "",
            "x-dead-letter-routing-key": Topologia.dlq(fila),
        }

    @staticmethod
    def espera_ms(tentativa: int, backoff_base_segundos: float) -> int:
        """Espera antes da tentativa N: base, 2x base, 4x base... (30 s, 60 s, 120 s)."""
        return int(backoff_base_segundos * 2 ** (tentativa - 1) * 1000)

    def declarar(self, canal, max_tentativas: int, backoff_base_segundos: float) -> None:
        for fila in (self.solicitada, self.status):
            canal.queue_declare(queue=self.dlq(fila), durable=True)
            canal.queue_declare(queue=fila, durable=True, arguments=self.argumentos_com_dlq(fila))

        for n in range(1, max_tentativas + 1):
            canal.queue_declare(
                queue=self.retry(n),
                durable=True,
                arguments={
                    "x-message-ttl": self.espera_ms(n, backoff_base_segundos),
                    "x-dead-letter-exchange": "",
                    "x-dead-letter-routing-key": self.solicitada,
                },
            )
