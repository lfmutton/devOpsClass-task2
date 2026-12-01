package com.exemplo.usuario.recomendacao.internal.controller;

import com.exemplo.usuario.recomendacao.internal.dto.AvaliacaoRagDTO;
import com.exemplo.usuario.recomendacao.internal.dto.AvaliacaoRequestDTO;
import com.exemplo.usuario.recomendacao.internal.dto.RagTraceDTO;
import com.exemplo.usuario.recomendacao.internal.service.AvaliacaoRagService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// Camada: CONTROLLER (interna do modulo recomendacao).
// Avaliacao offline do RAG com RAGAS: escolher um trace, pedir a avaliacao e ver as notas.
// Os erros (404 e 503) ficam em AvaliacaoRagErros.
@RestController
@RequestMapping("/api/recomendacoes")
@Tag(name = "Avaliacao do RAG")
@Profile("postgres")
public class AvaliacaoRagRestController {

    private final AvaliacaoRagService avaliacao;

    public AvaliacaoRagRestController(AvaliacaoRagService avaliacao) {
        this.avaliacao = avaliacao;
    }

    @GetMapping("/traces")
    @Operation(summary = "Ultimos traces de recomendacao (pergunta, contextos e resposta)")
    public List<RagTraceDTO> listarTraces() {
        return avaliacao.listarTraces();
    }

    // 202: a avaliacao vai para a fila avaliacao.solicitada; consulte pelo id.
    @PostMapping("/traces/{traceId}/avaliacao")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Avaliar um trace com RAGAS (referencia opcional)")
    public AvaliacaoRagDTO avaliar(@PathVariable Long traceId,
                                @RequestBody(required = false) AvaliacaoRequestDTO pedido) {
        return avaliacao.avaliar(traceId, pedido == null ? null : pedido.referencia());
    }

    @GetMapping("/avaliacoes")
    @Operation(summary = "Avaliacoes pedidas (mais novas primeiro)")
    public List<AvaliacaoRagDTO> listarAvaliacoes() {
        return avaliacao.listarAvaliacoes();
    }

    @GetMapping("/avaliacoes/{jobId}")
    @Operation(summary = "Resultado de uma avaliacao: PENDENTE, EM_EXECUCAO, CONCLUIDA (com as notas) ou FALHOU")
    public AvaliacaoRagDTO resultado(@PathVariable String jobId) {
        return avaliacao.resultado(jobId);
    }
}
