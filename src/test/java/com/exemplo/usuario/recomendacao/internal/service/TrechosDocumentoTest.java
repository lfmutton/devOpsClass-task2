package com.exemplo.usuario.recomendacao.internal.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.exemplo.usuario.documento.DocumentoPublicadoEvent;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

class TrechosDocumentoTest {

    private final DocumentoPublicadoEvent ementa = new DocumentoPublicadoEvent(5L, "Ementa SQL", 1L);

    @Test
    void documentoCurtoViraUmTrechoComOsMetadados() {
        List<Document> trechos = TrechosDocumento.de(ementa, "Nivel intermediario. Pre-requisito: SELECT basico.");

        assertThat(trechos).hasSize(1);
        Document trecho = trechos.get(0);
        assertThat(trecho.getText()).startsWith("Documento: Ementa SQL. Trecho: ").contains("Pre-requisito");
        assertThat(trecho.getMetadata())
                .containsEntry("origem", "DOCUMENTO")
                .containsEntry("documentoId", 5L)
                .containsEntry("titulo", "Ementa SQL")
                .containsEntry("cursoId", 1L);
    }

    @Test
    void documentoGeralNaoTemCursoId() {
        var politica = new DocumentoPublicadoEvent(6L, "Politica de treinamento", null);

        Document trecho = TrechosDocumento.de(politica, "Todo colaborador faz 20h por ano.").get(0);

        assertThat(trecho.getMetadata()).doesNotContainKey("cursoId").containsEntry("origem", "DOCUMENTO");
    }

    @Test
    void documentoLongoViraVariosTrechos() {
        String longo = "Modulo de JOINs, subconsultas e indices em bancos relacionais. ".repeat(400);

        List<Document> trechos = TrechosDocumento.de(ementa, longo);

        assertThat(trechos).hasSizeGreaterThan(1);
        assertThat(trechos).extracting(Document::getId).doesNotHaveDuplicates();
    }

    @Test
    void idFixoPorDocumentoETrechoParaReindexarSemDuplicar() {
        assertThat(TrechosDocumento.id(5L, 0)).isEqualTo(TrechosDocumento.id(5L, 0));
        assertThat(TrechosDocumento.id(5L, 0)).isNotEqualTo(TrechosDocumento.id(5L, 1));
        assertThat(TrechosDocumento.id(5L, 0)).isNotEqualTo(TrechosDocumento.id(6L, 0));
    }

    @Test
    void filtroApagaSoOsTrechosDoDocumento() {
        assertThat(TrechosDocumento.filtroDoDocumento(5L)).isEqualTo("documentoId == 5");
    }
}
