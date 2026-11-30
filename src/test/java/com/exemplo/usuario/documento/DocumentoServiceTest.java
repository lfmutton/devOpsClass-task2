package com.exemplo.usuario.documento;

import com.exemplo.usuario.curso.CursoService;
import com.exemplo.usuario.documento.dto.DocumentoRequestDTO;
import com.exemplo.usuario.documento.internal.domain.Documento;
import com.exemplo.usuario.documento.internal.repository.DocumentoRepository;
import com.exemplo.usuario.shared.RecursoNaoEncontradoException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DocumentoServiceTest {

    @Mock
    private DocumentoRepository repository;
    @Mock
    private CursoService cursoService;
    @Mock
    private ApplicationEventPublisher eventos;

    private DocumentoService service;

    @BeforeEach
    void setUp() {
        service = new DocumentoService(repository, cursoService, eventos);
    }

    private DocumentoRequestDTO dto(Long cursoId) {
        var dto = new DocumentoRequestDTO();
        dto.setTitulo("Ementa SQL Avancado");
        dto.setConteudo("Texto completo da ementa");
        dto.setTipo(TipoDocumento.EMENTA);
        dto.setCursoId(cursoId);
        return dto;
    }

    @Test
    void deveCriarDocumentoDeCursoValidandoOCursoEPublicandoEvento() {
        when(repository.save(any(Documento.class))).thenAnswer(inv -> inv.getArgument(0));

        var resultado = service.criar(dto(7L));

        verify(cursoService).buscarPorId(7L);
        assertEquals("Ementa SQL Avancado", resultado.titulo());
        assertEquals(7L, resultado.cursoId());
        assertNotNull(resultado.atualizadoEm());
        var captor = ArgumentCaptor.forClass(DocumentoPublicadoEvent.class);
        verify(eventos).publishEvent(captor.capture());
        assertEquals("Ementa SQL Avancado", captor.getValue().titulo());
        assertEquals(7L, captor.getValue().cursoId());
    }

    @Test
    void deveCriarDocumentoGeralSemConsultarCurso() {
        when(repository.save(any(Documento.class))).thenAnswer(inv -> inv.getArgument(0));

        var resultado = service.criar(dto(null));

        assertNull(resultado.cursoId());
        verify(cursoService, never()).buscarPorId(any());
    }

    @Test
    void naoDeveCriarDocumentoQuandoCursoNaoExiste() {
        doThrow(new RecursoNaoEncontradoException("Curso nao encontrado")).when(cursoService).buscarPorId(99L);

        assertThrows(RecursoNaoEncontradoException.class, () -> service.criar(dto(99L)));

        verify(repository, never()).save(any());
        verify(eventos, never()).publishEvent(any(Object.class));
    }

    @Test
    void deveAtualizarDocumentoEPublicarNovoEvento() {
        var existente = new Documento("Antigo", "Texto antigo", TipoDocumento.MATERIAL, null);
        when(repository.findById(1L)).thenReturn(Optional.of(existente));
        when(repository.save(any(Documento.class))).thenAnswer(inv -> inv.getArgument(0));

        var resultado = service.atualizar(1L, dto(null));

        assertEquals("Ementa SQL Avancado", resultado.titulo());
        assertEquals("Texto completo da ementa", existente.getConteudo());
        verify(eventos).publishEvent(any(DocumentoPublicadoEvent.class));
    }

    @Test
    void deveDevolverConteudoDoDocumento() {
        when(repository.findById(1L)).thenReturn(Optional.of(
                new Documento("Politica", "Texto da politica", TipoDocumento.POLITICA, null)));

        assertEquals("Texto da politica", service.buscarConteudo(1L));
    }

    @Test
    void deveLancarExcecaoQuandoDocumentoNaoExiste() {
        when(repository.findById(5L)).thenReturn(Optional.empty());

        var erro = assertThrows(RecursoNaoEncontradoException.class, () -> service.buscarConteudo(5L));

        assertEquals("Documento nao encontrado", erro.getMessage());
    }
}
