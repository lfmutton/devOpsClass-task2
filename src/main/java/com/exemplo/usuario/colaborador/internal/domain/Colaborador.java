package com.exemplo.usuario.colaborador.internal.domain;

import com.exemplo.usuario.shared.Texto;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// Camada: DOMINIO (interna do modulo colaborador).
// Colaborador da empresa que faz as avaliacoes e recebe as recomendacoes de cursos.
// Nome e e-mail sao Value Objects; cargo e area sao opcionais.
@Entity
@Table(name = "colaboradores")
public class Colaborador {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Embedded
    private NomeColaborador nome;

    @Embedded
    private EmailColaborador email;

    @Column(name = "cargo", length = 100)
    private String cargo;

    @Column(name = "area", length = 100)
    private String area;

    protected Colaborador() {
    }

    public Colaborador(String nome, String email, String cargo, String area) {
        this.nome = new NomeColaborador(nome);
        this.email = new EmailColaborador(email);
        this.cargo = Texto.opcional(cargo);
        this.area = Texto.opcional(area);
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome.getValor();
    }

    public String getEmail() {
        return email.getValor();
    }

    public String getCargo() {
        return cargo;
    }

    public String getArea() {
        return area;
    }
}
