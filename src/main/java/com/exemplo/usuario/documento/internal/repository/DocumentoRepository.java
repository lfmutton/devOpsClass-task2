package com.exemplo.usuario.documento.internal.repository;

import com.exemplo.usuario.documento.internal.domain.Documento;

import org.springframework.data.jpa.repository.JpaRepository;

// Repository de Documento (interno do modulo documento).
public interface DocumentoRepository extends JpaRepository<Documento, Long> {
}
