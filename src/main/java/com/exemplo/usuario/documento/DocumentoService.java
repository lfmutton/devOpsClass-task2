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
import java.util.Optional;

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
        return repository.findAll().stream().map(Documento::paraResposta).toList();
    }

    // Devolve o texto completo. O RAG (modulo recomendacao) chama este metodo ao receber o
    // DocumentoPublicadoEvent, para indexar o documento no pgvector.
    public String buscarConteudo(Long id) {
        return buscarEntidade(id).getConteudo();
    }

    @Transactional
    public DocumentoResponseDTO criar(DocumentoRequestDTO dto) {
        validarCurso(dto.cursoId());
        Documento documento = repository.save(
                new Documento(dto.titulo(), dto.conteudo(), dto.tipo(), dto.cursoId()));
        eventos.publishEvent(documento.paraEvento());
        return documento.paraResposta();
    }

    @Transactional
    public DocumentoResponseDTO atualizar(Long id, DocumentoRequestDTO dto) {
        Documento documento = buscarEntidade(id);
        validarCurso(dto.cursoId());
        documento.alterar(dto.titulo(), dto.conteudo(), dto.tipo(), dto.cursoId());
        eventos.publishEvent(repository.save(documento).paraEvento());
        return documento.paraResposta();
    }

    private Documento buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(RecursoNaoEncontradoException.com("Documento nao encontrado"));
    }

    // cursoId e opcional; quando informado, o curso precisa existir (404 se nao existir).
    private void validarCurso(Long cursoId) {
        Optional.ofNullable(cursoId).ifPresent(cursoService::buscarPorId);
    }
}
