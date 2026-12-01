package com.exemplo.usuario.treinamento.internal.service;

import java.time.Instant;

import com.exemplo.usuario.shared.RecursoNaoEncontradoException;
import com.exemplo.usuario.treinamento.internal.domain.MensagemRecebida;
import com.exemplo.usuario.treinamento.internal.domain.SolicitacaoTreinamento;
import com.exemplo.usuario.treinamento.internal.domain.StatusTreinamento;
import com.exemplo.usuario.treinamento.internal.mensageria.TreinamentoStatusMensagem;
import com.exemplo.usuario.treinamento.internal.repository.MensagemRecebidaRepository;
import com.exemplo.usuario.treinamento.internal.repository.SolicitacaoTreinamentoRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AtualizacaoStatusService {

    private static final Logger log = LoggerFactory.getLogger(AtualizacaoStatusService.class);

    private final SolicitacaoTreinamentoRepository solicitacoes;
    private final MensagemRecebidaRepository recebidas;

    public AtualizacaoStatusService(SolicitacaoTreinamentoRepository solicitacoes,
                                    MensagemRecebidaRepository recebidas) {
        this.solicitacoes = solicitacoes;
        this.recebidas = recebidas;
    }

    // Lanca IllegalArgumentException / RecursoNaoEncontradoException quando a mensagem
    // nao serve (o listener manda pra DLQ). Mensagem repetida e so ignorada.
    @Transactional
    public void aplicar(TreinamentoStatusMensagem msg) {
        if (msg.id() == null || msg.solicitacaoId() == null || msg.status() == null) {
            throw new IllegalArgumentException("mensagem fora do contrato: faltou id, solicitacaoId ou status");
        }
        StatusTreinamento novo = StatusTreinamento.valueOf(msg.status());
        if (novo == StatusTreinamento.PENDENTE) {
            throw new IllegalArgumentException("status PENDENTE nao vem do ml");
        }

        String mensagemId = msg.id().toString();
        if (recebidas.existsById(mensagemId)) {
            log.info("mensagem {} ja processada, ignorando", mensagemId);
            return;
        }

        SolicitacaoTreinamento solicitacao = solicitacoes.findById(msg.solicitacaoId())
                .orElseThrow(RecursoNaoEncontradoException.com(
                        "Solicitacao de treinamento " + msg.solicitacaoId() + " nao existe"));

        Instant agora = Instant.now();
        if (!solicitacao.atualizar(novo, msg.modeloVersao(), msg.erro(), agora)) {
            log.info("solicitacao {} ja esta em {}, ignorando {}", solicitacao.getId(), solicitacao.getStatus(), novo);
        }
        recebidas.save(new MensagemRecebida(mensagemId, agora));
    }
}
