package com.exemplo.usuario.treinamento.internal.mensageria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.net.ConnectException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.exemplo.usuario.treinamento.internal.domain.MensagemOutbox;
import com.exemplo.usuario.treinamento.internal.repository.MensagemOutboxRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

@ExtendWith(MockitoExtension.class)
class OutboxPublisherTest {

    @Mock
    private MensagemOutboxRepository outbox;

    @Mock
    private RabbitTemplate rabbit;

    private OutboxPublisher publisher;

    @BeforeEach
    void setUp() {
        publisher = new OutboxPublisher(outbox, rabbit);
    }

    private MensagemOutbox pendente() {
        return new MensagemOutbox(UUID.randomUUID(), FilasTreinamento.SOLICITADO, "{}", Instant.now());
    }

    @Test
    void marcaComoEnviadaQuandoOBrokerConfirma() {
        MensagemOutbox a = pendente();
        MensagemOutbox b = pendente();
        when(outbox.findTop50ByEnviadaEmIsNullOrderByCriadaEmAsc()).thenReturn(List.of(a, b));

        publisher.enviarPendentes();

        assertThat(a.enviada()).isTrue();
        assertThat(b.enviada()).isTrue();
        verify(outbox, times(2)).save(any());
    }

    @Test
    void comRabbitForaDoArAMensagemContinuaPendente() {
        MensagemOutbox a = pendente();
        MensagemOutbox b = pendente();
        when(outbox.findTop50ByEnviadaEmIsNullOrderByCriadaEmAsc()).thenReturn(List.of(a, b));
        when(rabbit.invoke(any())).thenThrow(new AmqpConnectException(new ConnectException("Connection refused")));

        publisher.enviarPendentes();

        assertThat(a.enviada()).isFalse();
        assertThat(a.getTentativas()).isEqualTo(1);
        assertThat(a.getUltimoErro()).contains("Connection refused");
        // para na primeira falha: nem tenta a segunda
        assertThat(b.getTentativas()).isZero();
    }
}
