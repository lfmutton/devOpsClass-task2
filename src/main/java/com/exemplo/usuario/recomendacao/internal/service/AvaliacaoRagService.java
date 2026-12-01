package com.exemplo.usuario.recomendacao.internal.service;

import com.exemplo.usuario.recomendacao.internal.domain.AvaliacaoRag;
import com.exemplo.usuario.recomendacao.internal.domain.RagTrace;
import com.exemplo.usuario.recomendacao.internal.dto.AvaliacaoRagDTO;
import com.exemplo.usuario.recomendacao.internal.dto.RagTraceDTO;
import com.exemplo.usuario.recomendacao.internal.mensageria.AvaliacaoSolicitadaMensagem;
import com.exemplo.usuario.recomendacao.internal.mensageria.FilasAvaliacao;
import com.exemplo.usuario.recomendacao.internal.repository.AvaliacaoRagRepository;
import com.exemplo.usuario.recomendacao.internal.repository.RagTraceRepository;
import com.exemplo.usuario.shared.RecursoNaoEncontradoException;
import com.exemplo.usuario.shared.outbox.Outbox;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Avaliacao offline do RAG (RAGAS) pela fila, no mesmo padrao do treinamento:
// grava a avaliacao PENDENTE e a mensagem avaliacao.solicitada na MESMA transacao (outbox).
// Nao fala com o rag-evaluation aqui: com ele fora do ar, o pedido espera na fila.
@Service
@Profile("postgres")
public class AvaliacaoRagService {

    private final RagTraceRepository traces;
    private final AvaliacaoRagRepository avaliacoes;
    private final Outbox outbox;

    public AvaliacaoRagService(RagTraceRepository traces, AvaliacaoRagRepository avaliacoes, Outbox outbox) {
        this.traces = traces;
        this.avaliacoes = avaliacoes;
        this.outbox = outbox;
    }

    // Ultimos 20 traces, do mais novo para o mais antigo.
    @Transactional(readOnly = true)
    public List<RagTraceDTO> listarTraces() {
        return traces.findTop20ByOrderByIdDesc().stream().map(RagTraceDTO::de).toList();
    }

    // referencia (ground truth) e opcional: com ela o RAGAS tambem calcula
    // context_precision e context_recall.
    @Transactional
    public AvaliacaoRagDTO avaliar(Long traceId, String referencia) {
        RagTrace trace = traces.findById(traceId)
                .orElseThrow(RecursoNaoEncontradoException.com("Trace nao encontrado"));
        Instant agora = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        String ref = Objects.requireNonNullElse(referencia, "").strip();
        UUID avaliacaoId = UUID.randomUUID();
        AvaliacaoRag avaliacao = avaliacoes.save(new AvaliacaoRag(avaliacaoId, trace.getId(), ref, agora));
        var mensagem = new AvaliacaoSolicitadaMensagem(UUID.randomUUID(), avaliacaoId, trace.getId(),
                trace.getPergunta(), trace.getResposta(), trace.getContextos(), ref, agora);
        outbox.registrar(mensagem.id(), FilasAvaliacao.SOLICITADA, mensagem);
        return avaliacao.paraDTO();
    }

    @Transactional(readOnly = true)
    public AvaliacaoRagDTO resultado(String id) {
        return paraUuid(id).flatMap(avaliacoes::findById).map(AvaliacaoRag::paraDTO)
                .orElseThrow(RecursoNaoEncontradoException.com("Avaliacao nao encontrada"));
    }

    @Transactional(readOnly = true)
    public List<AvaliacaoRagDTO> listarAvaliacoes() {
        return avaliacoes.findTop50ByOrderBySolicitadaEmDesc().stream().map(AvaliacaoRag::paraDTO).toList();
    }

    // id que nao e UUID nao existe: 404 (e nao 400)
    private static Optional<UUID> paraUuid(String id) {
        try {
            return Optional.of(UUID.fromString(id));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
