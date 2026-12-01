// Modulo DOCUMENTO.
// Guarda os documentos institucionais (ementas, trilhas, politicas...) que o RAG consulta.
// API publica: DocumentoService, TipoDocumento, DocumentoPublicadoEvent e o pacote dto.
// Detalhes privados (entidade, repository e controller) ficam em .internal.
// O RAG fica sabendo de documento novo ou alterado pelo DocumentoPublicadoEvent (evento interno).
// Dependencias permitidas: curso (CursoService) e shared. O cursoId e guardado so como numero.
package com.exemplo.usuario.documento;
