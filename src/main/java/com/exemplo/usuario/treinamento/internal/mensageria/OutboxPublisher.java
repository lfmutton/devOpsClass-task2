package com.exemplo.usuario.treinamento.internal.mensageria;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import com.exemplo.usuario.treinamento.internal.domain.MensagemOutbox;
import com.exemplo.usuario.treinamento.internal.repository.MensagemOutboxRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// Le o outbox e publica no RabbitMQ. So marca como enviada depois do confirm do broker.
// Se cair entre o envio e a marcacao, a mensagem vai de novo; o ml ignora pelo id (idempotente).
@Component
@ConditionalOnProperty(name = "plataforma.treinamento.outbox.habilitado", havingValue = "true", matchIfMissing = true)
public class OutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);
    private static final long TIMEOUT_CONFIRM_MS = 5000;

    private final MensagemOutboxRepository outbox;
    private final RabbitTemplate rabbit;

    public OutboxPublisher(MensagemOutboxRepository outbox, RabbitTemplate rabbit) {
        this.outbox = outbox;
        this.rabbit = rabbit;
    }

    @Scheduled(fixedDelayString = "${plataforma.treinamento.outbox.intervalo-ms:2000}")
    public void enviarPendentes() {
        for (MensagemOutbox mensagem : outbox.findTop50ByEnviadaEmIsNullOrderByCriadaEmAsc()) {
            try {
                enviar(mensagem);
                mensagem.marcarEnviada(Instant.now());
                outbox.save(mensagem);
            } catch (AmqpException e) {
                mensagem.registrarFalha(e.getMessage());
                outbox.save(mensagem);
                // broker fora do ar: para aqui e tenta tudo de novo na proxima rodada
                log.warn("RabbitMQ indisponivel, mensagem {} continua no outbox: {}", mensagem.getId(), e.getMessage());
                return;
            }
        }
    }

    private void enviar(MensagemOutbox mensagem) {
        Message amqp = MessageBuilder.withBody(mensagem.getPayload().getBytes(StandardCharsets.UTF_8))
                .setContentType("application/json")
                .setContentEncoding("utf-8")
                .setMessageId(mensagem.getId().toString())
                .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                .build();
        rabbit.invoke(ops -> {
            ops.send("", mensagem.getFila(), amqp);
            ops.waitForConfirmsOrDie(TIMEOUT_CONFIRM_MS);
            return null;
        });
    }
}
