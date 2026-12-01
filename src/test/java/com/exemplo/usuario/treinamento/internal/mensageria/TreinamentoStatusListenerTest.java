package com.exemplo.usuario.treinamento.internal.mensageria;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.nio.charset.StandardCharsets;

import com.exemplo.usuario.shared.RecursoNaoEncontradoException;
import com.exemplo.usuario.treinamento.internal.service.AtualizacaoStatusService;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.rabbitmq.client.Channel;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

@ExtendWith(MockitoExtension.class)
class TreinamentoStatusListenerTest {

    private static final long TAG = 42L;

    @Mock
    private AtualizacaoStatusService atualizacao;

    @Mock
    private Channel channel;

    private TreinamentoStatusListener listener;

    @BeforeEach
    void setUp() {
        listener = new TreinamentoStatusListener(atualizacao, JsonMapper.builder().findAndAddModules().build());
    }

    private Message mensagem(String corpo) {
        MessageProperties props = new MessageProperties();
        props.setDeliveryTag(TAG);
        return new Message(corpo.getBytes(StandardCharsets.UTF_8), props);
    }

    // exemplo de contracts/mensagens/treinamento.status.schema.json
    private static final String CONCLUIDO = """
            {"id":"8a4e1b2c-3d4e-4f5a-8b6c-7d8e9f0a1b2c","solicitacaoId":10,
             "status":"CONCLUIDO","modeloVersao":"v3","erro":null}""";

    @Test
    void daAckDepoisDeAtualizar() throws Exception {
        listener.receber(mensagem(CONCLUIDO), channel);

        verify(atualizacao).aplicar(any());
        verify(channel).basicAck(TAG, false);
        verify(channel, never()).basicNack(TAG, false, false);
    }

    @Test
    void jsonQuebradoVaiPraDlq() throws Exception {
        listener.receber(mensagem("{nao e json"), channel);

        verify(channel).basicNack(TAG, false, false);
        verify(channel, never()).basicAck(TAG, false);
    }

    @Test
    void solicitacaoInexistenteVaiPraDlq() throws Exception {
        doThrow(new RecursoNaoEncontradoException("nao existe")).when(atualizacao).aplicar(any());

        listener.receber(mensagem(CONCLUIDO), channel);

        verify(channel).basicNack(TAG, false, false);
    }
}
