package com.exemplo.usuario.recomendacao.internal.service;

import com.exemplo.usuario.recomendacao.internal.client.AvaliacaoRagClient;
import com.exemplo.usuario.recomendacao.internal.client.JobAvaliacao;
import com.exemplo.usuario.recomendacao.internal.client.PedidoAvaliacao;
import com.exemplo.usuario.recomendacao.internal.domain.RagTrace;
import com.exemplo.usuario.recomendacao.internal.dto.RagTraceDTO;
import com.exemplo.usuario.recomendacao.internal.repository.RagTraceRepository;
import com.exemplo.usuario.shared.RecursoNaoEncontradoException;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

// Avaliacao offline do RAG: pega um trace gravado pela recomendacao e manda para o
// rag-evaluation (RAGAS). A nota fica no servico Python; o core so pede e consulta.
@Service
@Profile("postgres")
public class AvaliacaoRagService {

    private final RagTraceRepository traces;
    private final AvaliacaoRagClient client;

    public AvaliacaoRagService(RagTraceRepository traces, AvaliacaoRagClient client) {
        this.traces = traces;
        this.client = client;
    }

    // Ultimos 20 traces, do mais novo para o mais antigo.
    public List<RagTraceDTO> listarTraces() {
        return traces.findTop20ByOrderByIdDesc().stream().map(RagTraceDTO::de).toList();
    }

    // referencia (ground truth) e opcional: com ela o RAGAS tambem calcula
    // context_precision e context_recall.
    public JobAvaliacao avaliar(Long traceId, String referencia) {
        RagTrace trace = traces.findById(traceId)
                .orElseThrow(RecursoNaoEncontradoException.com("Trace nao encontrado"));
        return client.avaliar(new PedidoAvaliacao(trace.getId(), trace.getPergunta(),
                trace.getResposta(), trace.getContextos(), referencia == null ? "" : referencia.strip()));
    }

    public JobAvaliacao resultado(String jobId) {
        return client.buscar(jobId);
    }

    public List<JobAvaliacao> listarAvaliacoes() {
        return client.listar();
    }
}
