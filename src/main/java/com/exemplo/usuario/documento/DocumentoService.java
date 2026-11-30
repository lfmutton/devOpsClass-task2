package com.exemplo.usuario.documento;

import com.exemplo.usuario.curso.CursoService;
import com.exemplo.usuario.documento.dto.DocumentoRequestDTO;
import com.exemplo.usuario.documento.dto.DocumentoResponseDTO;
import com.exemplo.usuario.documento.internal.domain.Documento;
import com.exemplo.usuario.documento.internal.repository.DocumentoRepository;
import com.exemplo.usuario.shared.RecursoNaoEncontradoException;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Camada: SERVICE (API publica do modulo documento).
// Valida o curso pela API publica do modulo curso (CursoService), nunca pelo repository dele.
@Service
public class DocumentoService {

    private final DocumentoRepository repository;
    private final CursoService cursoService;
    private final ApplicationEventPublisher eventos;

    public DocumentoService(DocumentoRepository repository,
                            CursoService cursoService,
                            ApplicationEventPublisher eventos) {
        this.repository = repository;
        this.cursoService = cursoService;
        this.eventos = eventos;
    }

    public List<DocumentoResponseDTO> listarTodos() {
        return repository.findAll().stream().map(this::toDTO).toList();
    }

    // Devolve o texto completo; e o que o RAG busca pela URL do evento.
    public String buscarConteudo(Long id) {
        return buscarEntidade(id).getConteudo();
    }

    @Transactional
    public DocumentoResponseDTO criar(DocumentoRequestDTO dto) {
        validarCurso(dto.getCursoId());
        Documento documento = repository.save(
                new Documento(dto.getTitulo(), dto.getConteudo(), dto.getTipo(), dto.getCursoId()));
        publicar(documento);
        return toDTO(documento);
    }

    @Transactional
    public DocumentoResponseDTO atualizar(Long id, DocumentoRequestDTO dto) {
        Documento documento = buscarEntidade(id);
        validarCurso(dto.getCursoId());
        documento.alterar(dto.getTitulo(), dto.getConteudo(), dto.getTipo(), dto.getCursoId());
        publicar(repository.save(documento));
        return toDTO(documento);
    }

    private Documento buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(RecursoNaoEncontradoException.com("Documento nao encontrado"));
    }

    // cursoId e opcional; quando informado, o curso precisa existir (404 se nao existir).
    private void validarCurso(Long cursoId) {
        if (cursoId != null) {
            cursoService.buscarPorId(cursoId);
        }
    }

    // O envio para a fila acontece so depois do commit (ver DocumentoPublicadoListener).
    private void publicar(Documento documento) {
        eventos.publishEvent(new DocumentoPublicadoEvent(
                documento.getId(), documento.getTitulo(), documento.getCursoId()));
    }

    private DocumentoResponseDTO toDTO(Documento d) {
        return new DocumentoResponseDTO(d.getId(), d.getTitulo(), d.getTipo(), d.getCursoId(), d.getAtualizadoEm());
    }
}
