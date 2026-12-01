package com.exemplo.usuario.recomendacao.internal.service;

import com.exemplo.usuario.documento.DocumentoPublicadoEvent;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;

// Quebra um documento institucional (ementa, trilha, politica...) em trechos para o pgvector.
// Documento longo vira varios trechos: a busca devolve so o pedaco relevante, nao o texto inteiro.
final class TrechosDocumento {

    static final String ORIGEM = "DOCUMENTO";

    private static final TokenTextSplitter DIVISOR = new TokenTextSplitter();

    private TrechosDocumento() {
    }

    static List<Document> de(DocumentoPublicadoEvent evento, String conteudo) {
        List<Document> pedacos = DIVISOR.split(new Document(conteudo));
        List<Document> trechos = new ArrayList<>();
        for (int i = 0; i < pedacos.size(); i++) {
            String texto = "Documento: " + evento.titulo() + ". Trecho: " + pedacos.get(i).getText();
            trechos.add(new Document(id(evento.documentoId(), i), texto, metadados(evento)));
        }
        return trechos;
    }

    // ID fixo por documento e posicao do trecho: reindexar nao duplica.
    static String id(Long documentoId, int trecho) {
        return UUID.nameUUIDFromBytes(("documento-" + documentoId + "-" + trecho).getBytes(StandardCharsets.UTF_8))
                .toString();
    }

    // Filtro usado para apagar os trechos antigos de um documento antes de reindexar.
    static String filtroDoDocumento(Long documentoId) {
        return "documentoId == " + documentoId;
    }

    private static Map<String, Object> metadados(DocumentoPublicadoEvent evento) {
        Map<String, Object> metadados = new HashMap<>();
        metadados.put("origem", ORIGEM);
        metadados.put("documentoId", evento.documentoId());
        metadados.put("titulo", evento.titulo());
        // documento geral (politica, por exemplo) nao tem curso
        if (evento.cursoId() != null) {
            metadados.put("cursoId", evento.cursoId());
        }
        return metadados;
    }
}
