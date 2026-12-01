package com.exemplo.usuario.curso;

import com.exemplo.usuario.curso.dto.CursoResponseDTO;

// Evento publicado quando um curso e cadastrado.
public record CursoCriadoEvent(CursoResponseDTO curso) {
}